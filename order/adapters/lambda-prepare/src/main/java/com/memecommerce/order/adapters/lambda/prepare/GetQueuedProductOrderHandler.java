package com.memecommerce.order.adapters.lambda.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.wiring.prepare.ProductOrderQueueWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/* Route Path : GET /v2/orders/prepare/queue/{requestId} */
@Slf4j
public final class GetQueuedProductOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ProductOrderQueuePort queue;

  public GetQueuedProductOrderHandler() {
    this(ProductOrderQueueWiring.queue());
  }

  public GetQueuedProductOrderHandler(ProductOrderQueuePort queue) {
    this.queue = queue;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long started = System.nanoTime();
    try {
      String sub = AuthClaims.extractSub(new ApiGwV2RequestAdapter(event));
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("FORBIDDEN", "로그인이 필요합니다.", started);
      String requestId =
          event.getPathParameters() == null ? null : event.getPathParameters().get("requestId");
      UUID.fromString(requestId);
      return queue
          .getStatus(requestId, sub)
          .map(
              status ->
                  ApiSuccessResponses.ok(
                      StandardResponse.ok(status), started, context.getAwsRequestId()))
          .orElseGet(() -> ApiErrorResponses.notFound("NOT_FOUND", "주문 접수 내역이 없습니다.", started));
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", "requestId 형식이 올바르지 않습니다.", started);
    } catch (Exception exception) {
      log.error("product order queue status failed", exception);
      return ApiErrorResponses.serverError("QUEUE_ERROR", "주문 접수 상태를 조회할 수 없습니다.", started);
    }
  }
}
