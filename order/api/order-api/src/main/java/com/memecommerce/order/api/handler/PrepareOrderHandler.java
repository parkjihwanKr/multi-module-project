package com.memecommerce.order.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.infra.factory.OrderServiceFactory;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : orders-api-prepare
// Route Path : /v1/products/{productId}/orders/prepare
/**
 * orders-api이지만, API GATEWAY는 product-api로 정의함.
 * 이유 : order-api base url : `/v1` product-api base url : `/v1/products`
 * API GATEWAY는 prefix에 강하게 의존하여, 아무리 order-api안에 PrepareOrderHandler를 넣어도
 * prefix `/v1/products/**` 규칙에 의해서 products-api 안에서 PrepareOrderHandler를 찾기 때문
 * */
@Slf4j
public class PrepareOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final OrderServiceV1 orderService = OrderPorts.orderService();

  // JavaTimeModule 확인
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    // 1) sub 검증
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden("UNAUTHORIZED", "유효한 사용자 정보가 없습니다.", t0);

    try {
      // 2) route path parameter productId 추출
      String productId = Optional.ofNullable(request.pathParam("productId"))
          .map(String::trim)
          .orElse("");
      if (productId.isEmpty())
        return ApiErrorResponses.badRequest(
            "BAD_REQUEST", "productId path parameter가 비어 있습니다.", t0);

      // 3) Order 약식 준비 검증(orderId, idempotentKey, orderStatus)
      Order order = orderService.prepare(productId);

      // 4) OrderView
      OrderView view = OrderView.toIdempotencyKeyView(
          order.getId(), order.getIdempotencyKey(), order.getStatus().getCode());

      // 5) 응답 반환
      StandardResponse<OrderView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (IllegalArgumentException | NullPointerException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (IllegalStateException ise) {
      log.error("state error", ise);
      return ApiErrorResponses.serverError("SERVER-ERROR", ise.getMessage(), t0);
    } catch (RuntimeException re) {
      log.error("runtime", re);
      return ApiErrorResponses.serverError("SERVER-ERROR", re.getMessage(), t0);
    } catch (Exception e) {
      log.error("create order error", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", e.getMessage(), t0);
    }
  }

  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) return null;
    return claims.get("sub").toString();
  }
}
