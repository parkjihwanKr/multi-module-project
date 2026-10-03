package com.memecommerce.payment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.payment.api.converter.PaymentApiConverter;
import com.memecommerce.payment.api.dto.PaymentRequestDto;
import com.memecommerce.payment.contract.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/*
 * Lambda Func name : confirm-payment-adapters-v2-{deployEnv}
 * Route Path : POST /v2/payments/confirm
 * */
public class ConfirmPaymentHandlerV2
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private final PaymentApplicationServiceV1 paymentApplicationService;

  public ConfirmPaymentHandlerV2(PaymentApplicationServiceV1 paymentApplicationService) {
    this.paymentApplicationService = paymentApplicationService;
  }

  public ConfirmPaymentHandlerV2() {
    this(PaymentWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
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

      PaymentRequestDto.ConfirmOrderDto dto =
          OM.readValue(httpRequest.body(), PaymentRequestDto.ConfirmOrderDto.class);

      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      ConfirmOrderPaymentResponse response =
          paymentApplicationService.confirmOrder(
              PaymentApiConverter.toConfirmOrderPaymentRequest(dto, sub, uuidIdemKey));

      StandardResponse<ConfirmOrderPaymentResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (IllegalArgumentException badRequest) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), badRequest.getMessage(), t0);
    } catch (Exception e) {
      // 결제 승인 후 DynamoDB/Outbox 기록에서 실패할 수 있으므로 원인을 CloudWatch에 남긴다.
      context
          .getLogger()
          .log(
              "Confirm payment failed. requestId="
                  + context.getAwsRequestId()
                  + ", exception="
                  + e.getClass().getName()
                  + ", message="
                  + e.getMessage()
                  + System.lineSeparator());
      return ApiErrorResponses.serverError(
          "PAYMENT-CONFIRM-FAILED", "결제 승인 처리 중 서버 오류가 발생했습니다.", t0);
    }
  }
}
