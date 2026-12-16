package com.memecommerce.order.adapters.lambda.fulfillment;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.port.fulfillment.service.FulfillmentOrderServiceV1;
import com.memecommerce.order.port.fulfillment.usecase.command.RequestProductFulfillmentCommand;
import com.memecommerce.order.port.fulfillment.usecase.result.FulfillmentOrderResult;
import com.memecommerce.order.wiring.fulfillment.RequestProductFulfillmentOrderWiring;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : request-product-fulfillment-adapters
 * Route Path : POST /v1/seller/orders/{id}/fulfillment-requests
 */
@Slf4j
public class RequestProductFulfillmentHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final FulfillmentOrderServiceV1 applicationService;

  public RequestProductFulfillmentHandler(FulfillmentOrderServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public RequestProductFulfillmentHandler() {
    this(RequestProductFulfillmentOrderWiring.fulfillmentService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);

      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }
      String role = AuthClaims.extractRole(request);
      if (role == null || role.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }
      if (!"ROLE_SELLER".equals(role) && !"SELLER".equals(role)) {
        return ApiErrorResponses.forbidden("FORBIDDEN", "판매자 권한이 필요합니다.", startedAtNanos);
      }

      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String idempotencyKey = IdempotencyKeyValidator.requireValidRaw(rawIdemKey);

      String orderId =
          event.getPathParameters() == null ? null : event.getPathParameters().get("id");
      if (orderId == null || orderId.isBlank()) {
        return ApiErrorResponses.badRequest("BAD_REQUEST", "orderId는 필수입니다.", startedAtNanos);
      }

      FulfillmentOrderResult response =
          applicationService.request(
              RequestProductFulfillmentCommand.of(orderId, sub, idempotencyKey));

      StandardResponse<FulfillmentOrderResult> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));

    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("RequestProductFulfillmentHandler server error", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}
