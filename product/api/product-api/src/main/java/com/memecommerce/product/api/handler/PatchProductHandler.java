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
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.file.domain.service.FileServiceV1;
import com.memecommerce.file.infra.factory.FileServiceFactory;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.product.ProductPorts;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.port.service.ProductServiceV1;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@Slf4j
public class PatchProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ProductServiceV1 productService = ProductPorts.productService();
  private static final FileServiceV1 fileService = FileServiceFactory.fromEnv();
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build()
      .registerModule(new JavaTimeModule());
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  static {
    long t0 = System.nanoTime();
    try {
      // 1) Bean Validation 메타데이터 미리 로드 (DTO별 제약 캐시)
      VALIDATOR.getConstraintsForClass(ProductRequestDto.UpdateOneDto.class);

      // 2) Jackson 리더/라이터 준비 (직렬화 캐시 워밍업)
      OM.readerFor(ProductRequestDto.UpdateOneDto.class);
      OM.writerFor(ProductView.class);
      long ms = (System.nanoTime() - t0) / 1_000_000L;
      log.info("PatchProductHandler static light-init done ({} ms)", ms);
    } catch (Throwable th) {
      long ms = (System.nanoTime() - t0) / 1_000_000L;
      log.warn("PatchProductHandler static light-init skipped ({} ms): {}", ms, th.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {

    final long t0 = System.nanoTime();
    final String requestId = context.getAwsRequestId();

    try {
      // 1) 인증
      ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);
      String userSub = extractSub(req);
      if (userSub == null || userSub.isBlank()) {
        return ApiErrorResponses.forbidden("UNAUTHORIZED", "로그인이 필요합니다.", t0);
      }

      // 2) path에서 productId 추출
      String productId = Optional.ofNullable(event.getPathParameters())
          .map(m -> m.get("id")).map(String::trim).orElse("");
      if (productId.isBlank()) {
        return ApiErrorResponses.badRequest("INVALID_PATH", "상품 ID가 없습니다.", t0);
      }

      // 3) 기존 상품 로드(UX를 위해 빠른 소유자 확인; 서비스에서도 재확인)
      Product before = productService.findById(productId);
      if (!Objects.equals(before.getUserSub(), userSub)) {
        return ApiErrorResponses.forbidden("FORBIDDEN", "본인이 등록한 상품만 수정할 수 있습니다.", t0);
      }

      // 4) Body 파싱
      ProductRequestDto.UpdateOneDto dto;
      try {
        dto = OM.readValue(req.body(), ProductRequestDto.UpdateOneDto.class);
      } catch (JsonProcessingException jpe) {
        return ApiErrorResponses.badRequest("INVALID_JSON", "요청 본문 JSON 파싱 오류", t0);
      }

      // 5) 신규 파일 업로드가 있으면 업로드 → FileRef 변환
      List<FileRef> newFileRefs = new ArrayList<>();
      if (dto.getImages() != null && !dto.getImages().isEmpty()) {
        var stored = fileService.createProductImage(dto.getImages(), userSub, dto.getName());
        newFileRefs.addAll(
            ProductApiConverter.toFileRefList(stored, userSub, "product-images"));
      }
      if (dto.getCertificates() != null && !dto.getCertificates().isEmpty()) {
        var stored = fileService.createProductCert(dto.getCertificates(), userSub, "product-certificates", dto.getName());
        newFileRefs.addAll(
            ProductApiConverter.toFileRefList(stored, userSub, "product-certificates"));
      }

      // 6) Service가 검증/정책을 수행 / Factory는 조립만
      ProductUpdateSpec updateSpec = ProductApiConverter.toUpdateSpec(
          productId,
          userSub,
          dto.getName(),
          dto.getDescription(),
          dto.getQuantity(),
          dto.getCoverImageKey(),
          dto.getImageKeyList(),
          dto.getCertificateKeyList(),
          dto.getPrice(),
          newFileRefs,
          dto.getIsCertVisibility()
      );

      Product after = productService.update(updateSpec);

      // 7) 실제로 제거된 파일만 정리 (이미지/증명서)
      // 이미지
      Set<String> keepImagePairs = toPairSet(after.getImageList());
      List<FileRef> removedImages = optionalList(before.getImageList()).stream()
          .filter(fr -> !keepImagePairs.contains(pairOf(fr)))
          .toList();
      if (!removedImages.isEmpty()) {
        fileService.deleteProductFiles(
            userSub,
            removedImages.stream().map(FileRef::getFilePk).toList(),
            removedImages.stream().map(FileRef::getFileSk).toList()
        );
      }
      // 증명서
      Set<String> keepCertPairs = toPairSet(after.getCertificates());
      List<FileRef> removedCerts = optionalList(before.getCertificates()).stream()
          .filter(fr -> !keepCertPairs.contains(pairOf(fr)))
          .toList();
      if (!removedCerts.isEmpty()) {
        fileService.deleteProductFiles(
            userSub,
            removedCerts.stream().map(FileRef::getFilePk).toList(),
            removedCerts.stream().map(FileRef::getFileSk).toList()
        );
      }

      // 8) 응답 뷰
      ProductView view = ProductView.toView(
          after.getId(), after.getName(), after.getDescription(), after.getOwnerNickname(),
          after.getQuantity(), after.getPrice(), after.getStatus(), after.getCoverImageKey(),
          after.getImageKeyList(), after.getCreatedAt(),
          after.getCertificates(), after.getImageList(), after.isCertVisibility());

      var resp = OM.createObjectNode();
      resp.put("ok", true);
      resp.put("message", "상품 수정이 완료되었습니다.");
      resp.set("product", OM.valueToTree(view));
      return ApiSuccessResponses.ok(resp, t0, requestId);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (NoSuchElementException e) {
      return ApiErrorResponses.notFound("NOT_FOUND", e.getMessage(), t0);
    } catch (ConditionalCheckFailedException ccfe) {
      return ApiErrorResponses.conflict(
          "VERSION_CONFLICT", "다른 수정이 먼저 저장되었습니다. 화면을 새로고침 후 다시 시도하세요.", t0);
    } catch (ProductCustomException ce) {
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode), errorCode, ce.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("INTERNAL_ERROR", e.getMessage(), t0);
    }
  }

  public static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null) return null;
    Object v = claims.get("sub");
    return v == null ? null : v.toString();
  }

  /* ===== helpers ===== */

  private static List<FileRef> optionalList(List<FileRef> xs) {
    return xs == null ? List.of() : xs;
  }

  private static String pairOf(FileRef r) {
    return r.getFilePk() + "::" + r.getFileSk();
  }

  private static Set<String> toPairSet(List<FileRef> xs) {
    if (xs == null) return Set.of();
    return xs.stream().map(PatchProductHandler::pairOf).collect(Collectors.toSet());
  }
}
