package com.memecommerce.payment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.payment.api.converter.PaymentApiConverter;
import com.memecommerce.payment.api.dto.PaymentRequestDto;
import com.memecommerce.payment.port.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/*
* Lambda Func name : confirm-order-payment-handler
* Route Path : POST /v1/payments/confirm
* */
public class ConfirmOrderPaymentHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private final PaymentApplicationServiceV1 paymentApplicationService;

  public ConfirmOrderPaymentHandler(PaymentApplicationServiceV1 paymentApplicationService){
    this.paymentApplicationService = paymentApplicationService;
  }

  public ConfirmOrderPaymentHandler(){
    this(PlatformWiring.paymentApplicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) 시간 측정
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            t0);
      }

      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String uuidIdemKey = IdempotencyKeyValidator.requireValidRaw(rawIdemKey);

      PaymentRequestDto.ConfirmDto dto =
          OM.readValue(httpRequest.body(), PaymentRequestDto.ConfirmDto.class);

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      ConfirmOrderPaymentResponse response =
          paymentApplicationService.confirmOrder(
              PaymentApiConverter.toConfirmOrderRequest(dto, sub, uuidIdemKey));

      StandardResponse<ConfirmOrderPaymentResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (Exception e) {
      return ApiErrorResponses.badRequest("BAD-REQUEST", "BAD-REQUEST", t0);
    }
  }
}
