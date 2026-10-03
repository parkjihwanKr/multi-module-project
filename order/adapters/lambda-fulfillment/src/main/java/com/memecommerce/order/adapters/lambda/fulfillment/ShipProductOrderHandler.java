package com.memecommerce.order.adapters.lambda.fulfillment;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.port.fulfillment.service.FulfillmentOrderServiceV1;
import com.memecommerce.order.port.fulfillment.usecase.command.ShipProductOrderCommand;
import com.memecommerce.order.port.fulfillment.usecase.result.FulfillmentOrderResult;
import com.memecommerce.order.wiring.fulfillment.RequestProductFulfillmentOrderWiring;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : ship-product-orders-adapters
 * Route Path : POST /v1/seller/orders/{orderId}/ship
 */
@Slf4j
public class ShipProductOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final FulfillmentOrderServiceV1 fulfillmentService;

  public ShipProductOrderHandler(FulfillmentOrderServiceV1 fulfillmentService) {
    this.fulfillmentService = fulfillmentService;
  }

  public ShipProductOrderHandler() {
    this(RequestProductFulfillmentOrderWiring.fulfillmentService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);

    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden(
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
          t0);
    }
    String role = AuthClaims.extractRole(request);
    if (role == null || role.isBlank()) {
      return ApiErrorResponses.forbidden(
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
          GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
          t0);
    }
    if (!"ROLE_SELLER".equals(role) && !"SELLER".equals(role)) {
      return ApiErrorResponses.forbidden("FORBIDDEN", "판매자 권한이 필요합니다.", t0);
    }

    try {
      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String idempotencyKey = IdempotencyKeyValidator.requireValidRaw(rawIdemKey);

      String orderId =
          event.getPathParameters() == null ? null : event.getPathParameters().get("orderId");
      if (orderId == null || orderId.isBlank()) {
        return ApiErrorResponses.badRequest("BAD_REQUEST", "orderId는 필수입니다.", t0);
      }

      FulfillmentOrderResult response =
          fulfillmentService.ship(ShipProductOrderCommand.of(orderId, sub, idempotencyKey));

      StandardResponse<FulfillmentOrderResult> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", iae.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("ShipProductOrderHandler server error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }
}
