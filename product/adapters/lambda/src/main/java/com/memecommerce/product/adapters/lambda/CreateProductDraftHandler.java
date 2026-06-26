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
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.inventory.wiring.InventoryWiring;
import com.memecommerce.notification.wiring.NotificationWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.contract.app.ProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.wiring.ProductWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "create-product-draft-adapters"
// Route Path : POST /v1/products/drafts
@Slf4j
public class CreateProductDraftHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private final ProductApplicationServiceV1 productApplicationService;

  public CreateProductDraftHandler() {
    this(ProductWiring.productApplicationService(
        UserExportWiring.useOutboundPort(),
        FileExportWiring.outboundPort(),
        NotificationWiring.commandOutboundPort(),
        InventoryWiring.inventoryQueryOutboundPort(),
        CommerceCatalogOutboxWiring.outboundPort()
    ));
  }

  public CreateProductDraftHandler(
      ProductApplicationServiceV1 productApplicationService) {
    this.productApplicationService = productApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long t0 = System.nanoTime();

    // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

    try {
      // 3) 인증 토큰에서 사용자 식별자 sub를 추출한다.
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(),
            "인증 정보가 jwt token 안에 존재하지 않습니다.",
            t0);
      }

      // 4) 요청 Body를 상품 초안 생성 DTO로 역직렬화한다.
      ProductRequestDto.CreateDraftDto dto =
          OM.readValue(req.body(), ProductRequestDto.CreateDraftDto.class);

      // 5) 상품 초안 생성 DTO의 Bean Validation을 수행한다.
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR",
            joinMessages(violations),
            t0);
      }

      // 6) 상품 초안 생성 요청 객체를 생성하고 ApplicationService에 위임한다.
      CreateProductDraftResponse response =
          productApplicationService.createDraft(
              ProductApiConverter.toCreateRequest(dto, sub));

      // 7) 상품 초안 생성 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<CreateProductDraftResponse> payload =
          StandardResponse.ok(response);

      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(),
          bad.getMessage(),
          t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(),
          e.getMessage(),
          t0);
    }
  }

  private static String joinMessages(
      Set<ConstraintViolation<ProductRequestDto.CreateDraftDto>> violations) {
    return violations.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}
