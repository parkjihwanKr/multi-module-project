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
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.factory.FileServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.port.service.UserServiceV1;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CreateProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final UserServiceV1 userService = UserPorts.userService();
  private static final FileServiceV1 fileService = FileServiceFactory.fromEnv();
  private static final ProductServiceV1 productService = ProductPorts.productService();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build()
      .registerModule(new JavaTimeModule());

  // static 블록 수정
  static {
    long t0 = System.nanoTime();
    try {
      // 1) Bean Validation 메타데이터 미리 로드 (DTO별 제약 캐시)
      VALIDATOR.getConstraintsForClass(ProductRequestDto.CreateDto.class);
      VALIDATOR.getConstraintsForClass(ProductRequestDto.UpdateOneDto.class);

      // 2) Jackson 리더/라이터 준비 (직렬화 캐시 워밍업)
      OM.readerFor(ProductRequestDto.CreateDto.class);
      OM.readerFor(ProductRequestDto.UpdateOneDto.class);
      OM.writerFor(ProductView.class);
      OM.writerFor(List.class);   // 목록 응답 직렬화 캐시
      OM.writerFor(Map.class);    // 표준 ok/message 응답 직렬화 캐시

      long ms = (System.nanoTime() - t0) / 1_000_000L;
      log.info("CreateProductHandler static light-init done ({} ms)", ms);
    } catch (Throwable th) {
      long ms = (System.nanoTime() - t0) / 1_000_000L;
      log.warn("CreateProductHandler static light-init skipped ({} ms): {}", ms, th.toString());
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

      // 2) 파싱 + Bean Validation (형식/범위)
      ProductRequestDto.CreateDto dto
          = OM.readValue(req.body(), ProductRequestDto.CreateDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), t0);
      }

      // 3) 파일 업로드(있을 때만) → FileRef 변환
      List<FileRef> fileRefs = new ArrayList<>();
      if (dto.getCertificates() != null && !dto.getCertificates().isEmpty()) {
        List<StoredFileRef> certs =
            fileService.createProductCert(
                dto.getCertificates(), userSub, "product-certificates", nickname);
        fileRefs.addAll(
            ProductApiConverter.toFileRefList(
                certs, userSub, "product-certificates"));
      }
      if (dto.getImages() != null && !dto.getImages().isEmpty()) {
        List<StoredFileRef> imgs =
            fileService.createProductImage(dto.getImages(), userSub, nickname);
        fileRefs.addAll(
            ProductApiConverter.toFileRefList(imgs, userSub, "product-images"));
      }

      // 4) CreateSpec 조립 → 서비스(서비스가 비즈니스 검증/정책 최종 보장)
      ProductCreateSpec spec = ProductApiConverter.toCreateSpec(
          userSub, nickname, dto.getName(), dto.getDescription(),
          dto.getQuantity(), dto.getCoverImageKey(), dto.getImageKeyList(),
          dto.getCertificateKeyList(), dto.getPrice(), fileRefs);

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
    } catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest("INVALID_JSON", "요청 본문 JSON 파싱 오류", t0);
    } catch (ProductCustomException | UserCustomException ce){ //| FileCustomException ce) {
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode),
          errorCode, ce.getMessage(), t0);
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
