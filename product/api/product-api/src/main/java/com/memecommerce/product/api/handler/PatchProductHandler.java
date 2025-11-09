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
import com.memecommerce.common.types.FileMeta;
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
import com.memecommerce.product.api.dto.ProductRequestDto.UpdateOneDto;
import com.memecommerce.product.api.dto.ProductView;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.service.ProductServiceV1;
import com.memecommerce.product.infra.factory.ProductServiceFactory;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PatchProductHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final ProductServiceV1 productService = ProductServiceFactory.fromEnv();
  private static final UserServiceV1 userService = UserServiceFactory.fromEnv();
  private static final FileServiceV1 fileService = FileServiceFactory.fromEnv();

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  // OM은 인스턴스 → static final 로 승격
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build()
      .registerModule(new JavaTimeModule());

  // ---------- static warmup ----------
  static {
    long t0 = System.nanoTime();
    try {
      // 0) 공통 런타임 워밍 (TLS, Class/JIT 등)
      WarmupCore.base();

      // 1) 서비스/팩토리 로딩 보장 (클래스 로딩/자원 초기화 트리거)
      Objects.requireNonNull(productService);
      Objects.requireNonNull(userService);
      Objects.requireNonNull(fileService);

      // 2) DDB 커넥션 및 파티션키 워밍 (환경변수 기반)
      String usersTable    = System.getenv().getOrDefault("USERS_TABLE",    "memecommerce-users");
      String filesTable    = System.getenv().getOrDefault("FILES_TABLE",    "memecommerce-files");
      String productsTable = System.getenv().getOrDefault("PRODUCTS_TABLE", "memecommerce-products");
      if (usersTable != null && !usersTable.isBlank()) {
        // PK: sub
        WarmupDdb.warmup(AwsClients.DDB, usersTable, "sub");
      }
      if (filesTable != null && !filesTable.isBlank()) {
        // PK/SK(예시): userSub, fileId
        WarmupDdb.warmup(AwsClients.DDB, filesTable, "userSub", "fileId");
      }
      if (productsTable != null && !productsTable.isBlank()) {
        // PK/SK(예시): id, userSub
        WarmupDdb.warmup(AwsClients.DDB, productsTable, "id", "userSub");
      }

      // 3) Bean Validation 메타데이터 프리로드 (Update DTO)
      VALIDATOR.getConstraintsForClass(ProductRequestDto.UpdateOneDto.class);

      // 4) Jackson 바인딩 경로 고정 (Update DTO / View / 공용 타입)
      OM.readerFor(ProductRequestDto.UpdateOneDto.class);
      OM.writerFor(ProductView.class);
      OM.writerFor(FileMeta.class);
      OM.writerFor(StoredFileRef.class);
      OM.writerFor(List.class); // 리스트 직렬화 경로 JIT

      // 5) 샘플 JSON 역직렬화로 실제 Deserializer 캐시 고정 (Update 시나리오용)
      final String _sampleUpdateJson = """
    {
      "name": "수정 상품명",
      "description": "수정 설명",
      "quantity": 20,
      "price": 2000,
      "coverImageKey": "public/users/demo/products/x/images/2025/11/abc.png",
      "imageKeyList": [
        "public/users/demo/products/x/images/2025/11/abc.png",
        "public/users/demo/products/x/images/2025/11/def.png"
      ],
      "certificateKeyList": [
        "public/users/demo/products/x/certs/2025/11/c1.pdf"
      ]
    }
    """;
      OM.readValue(_sampleUpdateJson, ProductRequestDto.UpdateOneDto.class);

      // 6) 도메인 → 뷰 변환 경량 워밍
      ProductView.toView(
          UUID.randomUUID().toString(), "name", "desc",
          1L, 1L, "REVIEW_PENDING", "cover.png",
          List.of("public/users/demo/products/x/images/2025/11/abc.png"),
          Instant.now(), List.of(), List.of());

      // 7) 직렬화 경로 고정(Writer 캐시)
      OM.writeValueAsString(Map.of("ok", true));

      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.info("UpdateProductHandler static warmup: OK ({} ms) [users={}, files={}, products={}]",
          ms, usersTable, filesTable, productsTable);
    } catch (Throwable t) {
      long ms = (System.nanoTime() - t0) / 1_000_000;
      log.warn("UpdateProductHandler static warmup: FAILED ({} ms) - {}", ms, t.toString());
      // 실패해도 기능은 계속 동작해야 하므로 예외 전파하지 않음
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var req = new ApiGwV2RequestAdapter(event);
    String userSub = extractSub(req);

    try {
      // 0) path param 검증
      String productId = Optional.ofNullable(event.getPathParameters())
          .map(m -> m.get("id")).map(String::trim).orElse("");
      if (productId.isEmpty()) {
        return ApiErrorResponses.badRequest("INVALID_PATH", "상품 ID(path parameter)가 비어 있습니다.", t0);
      }

      // 1) 대상 상품 조회 + 소유권 확인
      Product before = productService.findById(productId);
      if (before == null) {
        return ApiErrorResponses.notFound("NOT_FOUND", "상품을 찾을 수 없습니다: " + productId, t0);
      }
      if (!before.getUserSub().equals(userSub)) {
        return ApiErrorResponses.forbidden("FORBIDDEN", "해당 유저는 해당 상품을 수정할 권한이 없습니다.", t0);
      }

      // 2) 권한/닉네임(업로드 경로용)
      String allowedUserNickname = userService.isAllowedRoleAndGetNickname(userSub);

      // 3) 요청 파싱 + Bean Validation
      ProductRequestDto.UpdateOneDto dto;
      try {
        dto = OM.readValue(req.body(), ProductRequestDto.UpdateOneDto.class);
      } catch (JsonProcessingException jpe) {
        return ApiErrorResponses.badRequest("INVALID_JSON", "요청 본문 JSON 파싱 오류", t0);
      }

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest("VALIDATION_ERROR", joinMessages(violations), t0);
      }

      // 4) 파일 업로드 처리 (있을 때만 호출)
      List<FileRef> fileRefs = new ArrayList<>();
      if (dto.getCertificates() != null && !dto.getCertificates().isEmpty()) {
        List<StoredFileRef> certs =
            fileService.createProductCert(dto.getCertificates(), userSub, "product-certificates", allowedUserNickname);
        fileRefs.addAll(ProductApiConverter.toFileRefList(certs, userSub, "product-certificates"));
      }
      if (dto.getImages() != null && !dto.getImages().isEmpty()) {
        List<StoredFileRef> imgs =
            fileService.createProductImage(dto.getImages(), userSub, allowedUserNickname);
        fileRefs.addAll(ProductApiConverter.toFileRefList(imgs, userSub, "product-images"));
      }

      // 5) UpdateSpec 생성 → Service → Factory(정책/파생키/정합성)
      ProductUpdateSpec spec = ProductApiConverter.toUpdateSpec(
          userSub,
          dto.getName(),
          dto.getDescription(),
          dto.getQuantity(),
          dto.getCoverImageKey(),
          dto.getImageKeyList(),
          dto.getCertificateKeyList(),
          dto.getPrice(),
          fileRefs
      );

      Product after = productService.update(spec);

      ProductView view = ProductView.toView(
          after.getId(), after.getName(), after.getDescription(),
          after.getQuantity(), after.getPrice(), after.getStatus(),
          after.getCoverImageKey(), after.getImageKeyList(),
          after.getCreatedAt(), after.getCertificates(), after.getImageList()
      );

      var resp = OM.createObjectNode();
      resp.put("ok", true);
      resp.put("message", "상품 수정이 접수되었습니다. 검토 후 반영됩니다.");
      resp.set("product", OM.valueToTree(view));
      return ApiSuccessResponses.ok(resp, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (NoSuchElementException nee) {
      return ApiErrorResponses.notFound("NOT_FOUND", nee.getMessage(), t0);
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

  private static String joinMessages(Set<ConstraintViolation<UpdateOneDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}
