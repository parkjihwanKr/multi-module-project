package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.ConfirmPaymentDto;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import com.memecommerce.promotion.port.usecase.response.PatchPromotionResponse;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : confirm-promotion-toss-payment-adapters
// Route Path : PATCH /v1/promotions/{id}/payment/confirm
@Slf4j
public class ConfirmPromotionTossPaymentHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private final PromotionApplicationServiceV1 applicationService;

  public ConfirmPromotionTossPaymentHandler() {
    this(PlatformWiring.promotionApplicationService());
  }

  public ConfirmPromotionTossPaymentHandler(PromotionApplicationServiceV1 applicationService) {
    this.applicationService = applicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      ConfirmPaymentDto dto = OM.readValue(httpRequest.body(), ConfirmPaymentDto.class);

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      PatchPromotionResponse response =
          applicationService.confirmPayment(
              PromotionApiConverter.toConfirmPaymentRequest(sub, id, dto));

      return ApiSuccessResponses.ok(
          StandardResponse.ok(response), t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), bad.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("Unexpected error in ConfirmPromotionTossPaymentHandler", e);
      return ApiErrorResponses.serverError(ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}

