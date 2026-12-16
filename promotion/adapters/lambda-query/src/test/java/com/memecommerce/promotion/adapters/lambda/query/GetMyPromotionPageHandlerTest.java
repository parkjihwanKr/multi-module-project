package com.memecommerce.promotion.adapters.lambda.query;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.GetMyPromotionPageRequest;
import com.memecommerce.promotion.contract.usecase.response.GetMyPromotionResponse;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class GetMyPromotionPageHandlerTest {

  @Test
  void clampsPageSizeAndPassesCursorForAuthenticatedUser() {
    AtomicReference<GetMyPromotionPageRequest> captured = new AtomicReference<>();
    GetPromotionApplicationServiceV1 service =
        proxy(
            GetPromotionApplicationServiceV1.class,
            (proxy, method, args) -> {
              if ("getMyPromotionPage".equals(method.getName())) {
                captured.set((GetMyPromotionPageRequest) args[0]);
                return PageResult.empty();
              }
              return null;
            });

    APIGatewayV2HTTPEvent event = event("99", "cursor-1", "seller-1");
    var response = new GetMyPromotionPageHandler(service).handleRequest(event, context());

    assertEquals(200, response.getStatusCode());
    assertEquals("seller-1", captured.get().getSub());
    assertEquals(20, captured.get().getPageRequest().getSize());
    assertEquals("cursor-1", captured.get().getPageRequest().getCursor());
  }

  @Test
  void rejectsRequestWithoutAuthenticatedUser() {
    GetPromotionApplicationServiceV1 service =
        proxy(GetPromotionApplicationServiceV1.class, (proxy, method, args) -> PageResult.empty());

    var response =
        new GetMyPromotionPageHandler(service).handleRequest(event("5", null, null), context());

    assertEquals(403, response.getStatusCode());
  }

  @Test
  void returnsPageWhenAnItemHasNoOptionalStatusHistory() {
    GetMyPromotionResponse item =
        GetMyPromotionResponse.of(
            "promotion-1",
            "PRODUCT",
            "product-1",
            "고양이 티셔츠",
            "seller-1",
            "MAIN_BANNER",
            "PAYMENT_PENDING",
            null,
            null,
            null,
            null,
            "프로모션",
            null,
            "70000",
            "2026-09-20T15:00:00Z",
            "2026-09-27T14:59:00Z",
            "2026-09-01T00:00:00Z",
            "2026-09-01T00:00:00Z",
            null);
    GetPromotionApplicationServiceV1 service =
        proxy(
            GetPromotionApplicationServiceV1.class,
            (proxy, method, args) ->
                "getMyPromotionPage".equals(method.getName())
                    ? PageResult.of(java.util.List.of(item), null)
                    : null);

    var response =
        new GetMyPromotionPageHandler(service)
            .handleRequest(event("5", null, "seller-1"), context());

    assertEquals(200, response.getStatusCode());
    assertEquals(true, response.getBody().contains("promotion-1"));
    assertEquals(true, response.getBody().contains("PAYMENT_PENDING"));
    assertEquals(true, response.getBody().contains("고양이 티셔츠"));
  }

  private static APIGatewayV2HTTPEvent event(String size, String cursor, String sub) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setQueryStringParameters(
        cursor == null ? Map.of("size", size) : Map.of("size", size, "cursor", cursor));
    if (sub != null) {
      var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
      authorizer.setLambda(Map.of("sub", sub));
      var requestContext = new APIGatewayV2HTTPEvent.RequestContext();
      requestContext.setAuthorizer(authorizer);
      event.setRequestContext(requestContext);
    }
    return event;
  }

  private static Context context() {
    return (Context)
        Proxy.newProxyInstance(
            GetMyPromotionPageHandlerTest.class.getClassLoader(),
            new Class<?>[] {Context.class},
            (proxy, method, args) ->
                "getAwsRequestId".equals(method.getName()) ? "request-1" : null);
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
  }
}
