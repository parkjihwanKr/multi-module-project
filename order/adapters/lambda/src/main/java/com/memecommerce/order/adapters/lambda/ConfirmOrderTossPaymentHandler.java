package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.payment.api.converter.PaymentApiConverter;
import com.memecommerce.payment.api.dto.PaymentRequestDto;
import com.memecommerce.payment.api.view.PaymentView;
import com.memecommerce.payment.port.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.usecase.response.ConfirmTossPaymentResponse;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.NoSuchElementException;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : confirm-order-toss-payment-adapters
 * Route Path : GET /v1/orders/{orderId}/payment/confirm
 */
@Slf4j
public class ConfirmOrderTossPaymentHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final PaymentApplicationServiceV1 PAYMENT_APPLICATION_SERVICE =
      PlatformWiring.paymentApplicationService();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "Authentication information is missing.", t0);
    }

    try {
      String orderId =
          Optional.ofNullable(event.getPathParameters())
              .map(params -> params.get("orderId"))
              .orElse(null);
      if (orderId == null || orderId.isBlank()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "route path orderId is required.", t0);
      }

      PaymentRequestDto.CreateOneDto dto =
          OM.readValue(request.body(), PaymentRequestDto.CreateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      ConfirmTossPaymentResponse confirmResponse =
          PAYMENT_APPLICATION_SERVICE.confirm(
              PaymentApiConverter.toConfirmRequest(dto, orderId, "TOSS"));

      PaymentView view = PaymentApiConverter.toView(confirmResponse);
      return ApiSuccessResponses.ok(
          StandardResponse.ok(view), t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      log.warn(bad.getMessage());
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), bad.getMessage(), t0);
    } catch (NoSuchElementException notFound) {
      log.warn(notFound.getMessage());
      return ApiErrorResponses.notFound("NOT_FOUND", notFound.getMessage(), t0);
    } catch (JsonProcessingException jsonError) {
      log.warn(jsonError.getMessage(), jsonError);
      return ApiErrorResponses.badRequest(
          ErrorCode.INVALID_JSON.getCode(), "Request body is not valid JSON.", t0);
    } catch (UnsupportedOperationException unsupported) {
      log.warn(unsupported.getMessage());
      return ApiErrorResponses.serverError(
          "NOT-SUPPORTED-PROVIDER-ERROR", unsupported.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("Unexpected error in ConfirmOrderTossPaymentHandler", e);
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "Temporary server error.", t0);
    }
  }
}

