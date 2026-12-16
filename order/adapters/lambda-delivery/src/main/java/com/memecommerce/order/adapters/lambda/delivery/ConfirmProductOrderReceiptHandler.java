package com.memecommerce.order.adapters.lambda.delivery;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.port.delivery.service.ConfirmProductOrderReceiptServiceV1;
import com.memecommerce.order.port.delivery.usecase.command.ConfirmProductOrderReceiptCommand;
import com.memecommerce.order.port.delivery.usecase.result.ConfirmProductOrderReceiptResult;
import com.memecommerce.order.wiring.delivery.OrderDeliveryWiring;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/** Lambda Func name: confirm-product-order-receipt-adapters. */
@Slf4j
public class ConfirmProductOrderReceiptHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ConfirmProductOrderReceiptServiceV1 applicationService;

  public ConfirmProductOrderReceiptHandler(ConfirmProductOrderReceiptServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public ConfirmProductOrderReceiptHandler() {
    this(OrderDeliveryWiring.confirmReceiptService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);

      String orderedSub = AuthClaims.extractSub(request);
      if (orderedSub == null || orderedSub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }

      String idempotencyKey =
          IdempotencyKeyValidator.requireValidRaw(
              HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER));
      String orderId =
          event.getPathParameters() == null ? null : event.getPathParameters().get("id");
      if (orderId == null || orderId.isBlank()) {
        return ApiErrorResponses.badRequest("BAD_REQUEST", "orderId는 필수입니다.", startedAtNanos);
      }

      ConfirmProductOrderReceiptResult response =
          applicationService.confirm(
              ConfirmProductOrderReceiptCommand.of(orderId, orderedSub, idempotencyKey));
      StandardResponse<ConfirmProductOrderReceiptResult> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("ConfirmProductOrderReceiptHandler server error", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}
