package com.memecommerce.promotion.adapters.lambda.query;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.GetPromotionMonthlyScheduleRequest;
import com.memecommerce.promotion.contract.usecase.response.GetPromotionMonthlyScheduleResponse;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class GetPromotionMonthlyScheduleHandlerTest {

  @Test
  void returnsMonthlyScheduleForAuthenticatedRequest() {
    AtomicReference<GetPromotionMonthlyScheduleRequest> captured = new AtomicReference<>();
    GetPromotionApplicationServiceV1 service = (GetPromotionApplicationServiceV1) Proxy.newProxyInstance(
        getClass().getClassLoader(), new Class<?>[] {GetPromotionApplicationServiceV1.class},
        (proxy, method, args) -> {
          if ("getMonthlySchedule".equals(method.getName())) {
            captured.set((GetPromotionMonthlyScheduleRequest) args[0]);
            return GetPromotionMonthlyScheduleResponse.of("2026-09", "MAIN_BANNER", List.of());
          }
          throw new UnsupportedOperationException(method.getName());
        });

    var response = new GetPromotionMonthlyScheduleHandler(service)
        .handleRequest(event(Map.of(
            "type", "MAIN_BANNER", "month", "2026-09", "timeZone", "Asia/Seoul")), context());

    assertEquals(200, response.getStatusCode());
    assertEquals("seller-1", captured.get().getSub());
    assertEquals("2026-09", captured.get().getMonth().toString());
    assertEquals("MAIN_BANNER", captured.get().getType());
    assertEquals("Asia/Seoul", captured.get().getTimeZone().getId());
  }

  private static APIGatewayV2HTTPEvent event(Map<String, String> query) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setQueryStringParameters(query);
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setLambda(Map.of("sub", "seller-1", "role", "SELLER"));
    var context = new APIGatewayV2HTTPEvent.RequestContext();
    context.setAuthorizer(authorizer);
    event.setRequestContext(context);
    return event;
  }

  private static Context context() {
    return (Context) Proxy.newProxyInstance(
        GetPromotionMonthlyScheduleHandlerTest.class.getClassLoader(), new Class<?>[] {Context.class},
        (proxy, method, args) -> "getAwsRequestId".equals(method.getName()) ? "request-1" : null);
  }
}
