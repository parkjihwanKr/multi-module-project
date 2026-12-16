package com.memecommerce.payment.adapters.lambda.burst.confirm;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.contract.retry.ExecutionBudget;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.payment.api.converter.PaymentApiConverter;
import com.memecommerce.payment.api.dto.PaymentRequestDto;
import com.memecommerce.payment.api.dto.PaymentResponseDto;
import com.memecommerce.payment.contract.app.ConfirmOrderPaymentApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.payment.wiring.burst.confirm.BurstConfirmPaymentWiring;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Duration;
import java.util.Objects;

// Route Path: POST /v2/payments/burst/confirm
public final class BurstConfirmPaymentHandlerV2
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private final ConfirmOrderPaymentApplicationServiceV1 applicationService;

  public BurstConfirmPaymentHandlerV2() {
    this(BurstConfirmPaymentWiring.applicationService());
  }

  public BurstConfirmPaymentHandlerV2(ConfirmOrderPaymentApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 측정
    long startedAtNanos = System.nanoTime();
    Duration remaining =
        Duration.ofMillis(
            context == null ? 29000 : Math.max(0, context.getRemainingTimeInMillis() - 1000));
    try (var budget = ExecutionBudget.start(remaining)) {
      var httpRequest = new ApiGwV2RequestAdapter(event);
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }

      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String uuidIdemKey = IdempotencyKeyValidator.requireValidRaw(rawIdemKey);

      PaymentRequestDto.ConfirmOrderDto dto =
          MAPPER.readValue(httpRequest.body(), PaymentRequestDto.ConfirmOrderDto.class);

      if (dto == null) {
        return ApiErrorResponses.badRequest("BAD_REQUEST", "요청 본문이 필요합니다.", startedAtNanos);
      }
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      }

      ConfirmOrderPaymentResponse response =
          applicationService.confirmOrder(
              PaymentApiConverter.toConfirmOrderPaymentRequest(dto, sub, uuidIdemKey));

      StandardResponse<PaymentResponseDto.ConfirmOrderDto> payload =
          StandardResponse.ok(PaymentResponseDto.ConfirmOrderDto.from(response));
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, context == null ? null : context.getAwsRequestId());
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", "요청 JSON 형식이 올바르지 않습니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (Exception exception) {
      // 결제 승인 후 DynamoDB/Outbox 기록에서 실패할 수 있으므로 원인을 CloudWatch에 남긴다.
      if (context != null)
        context
            .getLogger()
            .log(
                "Confirm payment failed. requestId="
                    + (context == null ? null : context.getAwsRequestId())
                    + ", exception="
                    + exception.getClass().getName()
                    + ", message="
                    + exception.getMessage()
                    + System.lineSeparator());
      return ApiErrorResponses.serverError(
          "PAYMENT-CONFIRM-FAILED", "결제 승인 처리 중 서버 오류가 발생했습니다.", startedAtNanos);
    }
  }
}
