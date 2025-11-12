package com.memecommerce.product.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.factory.FileServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.api.dto.ProductView;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.infra.factory.ProductServiceFactory;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CreateProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService = UserServiceFactory.fromEnv();
  private static final FileServiceV1 fileService = FileServiceFactory.fromEnv();
  private static final ProductServiceV1 productService = ProductServiceFactory.fromEnv();

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build()
      .registerModule(new JavaTimeModule());

  // ---------- static warmup ----------
  static {
    long t0 = System.nanoTime();
    try {
      // 0) 공통 런타임 기본 워밍
      WarmupCore.base();

      // 1) 서비스 로딩 보장
      Objects.requireNonNull(userService);
      Objects.requireNonNull(fileService);
      Objects.requireNonNull(productService);

      // 2) DDB 워밍(환경변수 기반)
      String usersTable    = System.getenv().getOrDefault("USERS_TABLE", "memecommerce-users");
      String filesTable    = System.getenv().getOrDefault("FILES_TABLE", "memecommerce-files");
      String productsTable = System.getenv().getOrDefault("PRODUCTS_TABLE", "memecommerce-products");
      if (!isBlank(usersTable))    WarmupDdb.warmup(AwsClients.DDB, usersTable, "sub");
      if (!isBlank(filesTable))    WarmupDdb.warmup(AwsClients.DDB, filesTable, "userSub", "fileId");
      if (!isBlank(productsTable)) WarmupDdb.warmup(AwsClients.DDB, productsTable, "id", "userSub");

      // 3) Bean Validation 메타데이터 프리로드
      VALIDATOR.getConstraintsForClass(ProductRequestDto.CreateDto.class);

      // 4) Jackson 바인딩 경로 고정
      OM.readerFor(ProductRequestDto.CreateDto.class);
      OM.writerFor(ProductView.class);
      OM.writerFor(List.class);
      // 샘플 역/직렬화 경로 워밍
      final String sample = """
        {"name":"샘플","description":"설명","quantity":10,"price":100}
      """;
      OM.readValue(sample, ProductRequestDto.CreateDto.class);
      OM.writeValueAsString(Map.of("ok", true));

      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.info("CreateProductHandler static warmup OK ({} ms)", ms);
    } catch (Throwable th) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("CreateProductHandler static warmup FAILED ({} ms): {}", ms, th.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

    try {
      // 1) 인증
      String userSub = extractSub(req);
      if (userSub == null) {
        return ApiErrorResponses.badRequest("UNAUTHORIZED", "no sub", t0);
      }
      String nickname = userService.isAllowedRoleAndGetNickname(userSub);

      // 2) 요청 파싱 + Bean Validation
      ProductRequestDto.CreateDto dto;
      try {
        dto = OM.readValue(req.body(), ProductRequestDto.CreateDto.class);
      } catch (JsonProcessingException jpe) {
        return ApiErrorResponses.badRequest("INVALID_JSON", "요청 본문 JSON 파싱 오류", t0);
      }
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest("VALIDATION_ERROR", joinMessages(violations), t0);
      }

      // 3) 파일 업로드(있을 때만)
      List<FileRef> fileRefs = new ArrayList<>();
      if (dto.getCertificates() != null && !dto.getCertificates().isEmpty()) {
        List<StoredFileRef> certs =
            fileService.createProductCert(
                dto.getCertificates(), userSub, "product-certificates", nickname);
        fileRefs.addAll(
            ProductApiConverter.toFileRefList(certs, userSub, "product-certificates"));
      }
      if (dto.getImages() != null && !dto.getImages().isEmpty()) {
        List<StoredFileRef> imgs =
            fileService.createProductImage(dto.getImages(), userSub, nickname);
        fileRefs.addAll(
            ProductApiConverter.toFileRefList(imgs, userSub, "product-images"));
      }

      // 4) CreateSpec → Service
      ProductCreateSpec spec = ProductApiConverter.toCreateSpec(
          userSub, nickname, dto.getName(), dto.getDescription(), dto.getQuantity(),
          dto.getCoverImageKey(), dto.getImageKeyList(), dto.getCertificateKeyList(),
          dto.getPrice(), fileRefs);

      Product product = productService.create(spec);

      // 5) 응답
      ProductView view = ProductView.toView(
          product.getId(), product.getName(), product.getDescription(),
          product.getOwnerNickname(), product.getQuantity(), product.getPrice(),
          product.getStatus(), product.getCoverImageKey(), product.getImageKeyList(),
          product.getCreatedAt(), product.getCertificates(), product.getImageList(),
          product.isCertVisibility());

      var resp = OM.createObjectNode();
      resp.put("ok", true);
      resp.put("message", "차후 알림을 통해, 상품 등록 절차 및 상황을 알려드리겠습니다.");
      resp.set("product", OM.valueToTree(view));

      return ApiSuccessResponses.ok(resp, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER_ERROR", e.getMessage(), t0);
    }
  }

  public static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null) return null;
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }

  private static String joinMessages(Set<ConstraintViolation<ProductRequestDto.CreateDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }

  private static boolean isBlank(String s){
    return s==null || s.isBlank();
  }
}
