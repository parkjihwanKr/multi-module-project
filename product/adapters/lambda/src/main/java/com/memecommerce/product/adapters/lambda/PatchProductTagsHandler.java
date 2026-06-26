package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.outbox.wiring.CommerceCatalogOutboxWiring;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.inventory.wiring.InventoryWiring;
import com.memecommerce.notification.wiring.NotificationWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto.PatchTagsDto;
import com.memecommerce.product.contract.app.ProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.response.PatchProductTagsResponse;
import com.memecommerce.product.wiring.ProductWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "patch-product-tags-adapters"
// Route Path : PATCH /v1/products/{id}/tags
@Slf4j
public class PatchProductTagsHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private final ProductApplicationServiceV1 productApplicationService;

  public PatchProductTagsHandler() {
    this(ProductWiring.productApplicationService(
        UserExportWiring.useOutboundPort(),
        FileExportWiring.outboundPort(),
        NotificationWiring.commandOutboundPort(),
        InventoryWiring.inventoryQueryOutboundPort(),
        CommerceCatalogOutboxWiring.outboundPort()
    ));
  }

  public PatchProductTagsHandler(ProductApplicationServiceV1 productApplicationService) {
    this.productApplicationService = productApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {

    long t0 = System.nanoTime();

    try {
      // 1) 인증 정보 확인
      ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(req);
      String role = AuthClaims.extractRole(req);
      validateAccess(sub, role);

      // 2) Route Path id 추출
      String id = GatewayRequestParams.requirePathParam(req, "id");

      // 3) 요청 Body 파싱 및 검증
      PatchTagsDto dto = OM.readValue(req.body(), PatchTagsDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), t0);
      }

      // 4) 상품 태그 수정 처리
      PatchProductTagsResponse response =
          productApplicationService.patchTags(
              ProductApiConverter.toPatchTagsRequest(id, sub, role, dto));

      StandardResponse<PatchProductTagsResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (NoSuchElementException e) {
      return ApiErrorResponses.notFound("NOT_FOUND", e.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("INTERNAL_ERROR", e.getMessage(), t0);
    }
  }

  private static String joinMessages(Set<ConstraintViolation<PatchTagsDto>> violations) {
    return violations.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }

  private void validateAccess(String sub, String role) {
    if (sub == null || sub.isBlank()) {
      throw new IllegalArgumentException("인증 정보가 jwt token 안에 존재하지 않습니다.");
    }

    if (role == null || role.isBlank()) {
      throw new IllegalArgumentException("Product 태그 수정 권한 정보가 없습니다.");
    }

    if (!"SELLER".equals(normalizeRole(role))) {
      throw new IllegalArgumentException("Product 태그를 수정할 권한이 없습니다.");
    }
  }

  private String normalizeRole(String authority) {
    String prefix = "ROLE_";
    String normalizedAuthority = authority.toUpperCase(Locale.ROOT);
    if (!normalizedAuthority.startsWith(prefix)) {
      return normalizedAuthority;
    }
    return normalizedAuthority.substring(prefix.length());
  }
}
