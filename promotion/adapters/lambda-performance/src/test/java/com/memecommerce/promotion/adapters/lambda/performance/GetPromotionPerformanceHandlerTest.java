package com.memecommerce.promotion.adapters.lambda.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.promotion.contract.app.GetDailyPerformancePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionPerformanceResponse;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GetPromotionPerformanceHandlerTest {
  @Test
  void returnsPerformanceForAuthenticatedPromotionOwner() {
    GetDailyPerformancePromotionApplicationServiceV1 service = request ->
        GetPromotionPerformanceResponse.of("promotion-1", "product-1", "PRODUCT", "상품",
            GetPromotionPerformanceResponse.PeriodPerformanceResponse.of("2026-09-01T00:00:00Z", "2026-09-07T00:00:00Z", 10, 2),
            GetPromotionPerformanceResponse.ComparedPerformanceResponse.of("2026-09-01T00:00:00Z", "2026-09-07T00:00:00Z", 10, 2, 5, 1), List.of());
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setPathParameters(Map.of("id", "promotion-1"));
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer(); authorizer.setLambda(Map.of("sub", "seller-1"));
    var requestContext = new APIGatewayV2HTTPEvent.RequestContext(); requestContext.setAuthorizer(authorizer); event.setRequestContext(requestContext);
    var response = new GetPromotionPerformanceHandler(service).handleRequest(event, context());
    assertEquals(200, response.getStatusCode());
    assertEquals(true, response.getBody().contains("promotion-1"));
  }

  private static Context context() { return (Context) Proxy.newProxyInstance(GetPromotionPerformanceHandlerTest.class.getClassLoader(), new Class<?>[] {Context.class}, (proxy, method, args) -> "getAwsRequestId".equals(method.getName()) ? "request-1" : null); }
}
