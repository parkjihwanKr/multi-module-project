package com.memecommerce.promotion.adapters.lambda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.promotion.contract.app.PatchPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class PatchPromotionHandlerTest {

  @Test
  void passesValidPatchRequestToApplicationService() {
    AtomicReference<PatchPromotionRequest> captured = new AtomicReference<>();
    PatchPromotionApplicationServiceV1 service =
        request -> {
          captured.set(request);
          return response();
        };

    var result =
        new PatchPromotionHandler(service)
            .handleRequest(
                event("{\"status\":\"DRAFT_SUBMITTED\",\"title\":\"수정된 프로모션\"}"), context());

    assertEquals(200, result.getStatusCode());
    assertEquals("seller-1", captured.get().getSub());
    assertEquals("promotion-1", captured.get().getId());
    assertEquals("수정된 프로모션", captured.get().getTitle());
  }

  @Test
  void rejectsEmptyPatchRequestBeforeCallingApplicationService() {
    AtomicReference<PatchPromotionRequest> captured = new AtomicReference<>();
    PatchPromotionApplicationServiceV1 service =
        request -> {
          captured.set(request);
          return response();
        };

    var result =
        new PatchPromotionHandler(service)
            .handleRequest(event("{\"status\":\"DRAFT_SUBMITTED\"}"), context());

    assertEquals(400, result.getStatusCode());
    assertFalse(captured.get() != null);
    assertTrue(result.getBody().contains("수정할 프로모션 필드가 최소 1개 이상 필요합니다."));
  }

  private static APIGatewayV2HTTPEvent event(String body) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setBody(body);
    event.setPathParameters(Map.of("id", "promotion-1"));
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setLambda(Map.of("sub", "seller-1", "role", "SELLER"));
    var requestContext = new APIGatewayV2HTTPEvent.RequestContext();
    requestContext.setAuthorizer(authorizer);
    event.setRequestContext(requestContext);
    return event;
  }

  private static PatchPromotionResponse response() {
    return PatchPromotionResponse.of(
        "promotion-1",
        "EMOJI",
        "emoji-1",
        "seller-1",
        "MAIN-BANNER",
        "PAYMENT_PENDING",
        null,
        null,
        "수정된 프로모션",
        "설명",
        "70000",
        "2026-09-20T15:00:00Z",
        "2026-09-27T14:59:00Z",
        "2026-09-01T00:00:00Z",
        "2026-09-01T00:00:00Z",
        null);
  }

  private static Context context() {
    return (Context)
        Proxy.newProxyInstance(
            PatchPromotionHandlerTest.class.getClassLoader(),
            new Class<?>[] {Context.class},
            (proxy, method, args) ->
                "getAwsRequestId".equals(method.getName()) ? "request-1" : null);
  }
}
