package com.memecommerce.settlement.adapters.lambda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.settlement.contract.usecase.response.RecordSettlementPayoutResponse;
import com.memecommerce.settlement.contract.usecase.response.SettlementPageResponse;
import com.memecommerce.settlement.contract.usecase.response.SettlementPolicyAcceptanceResponse;
import com.memecommerce.settlement.contract.usecase.response.SettlementPolicyResponse;
import com.memecommerce.settlement.wiring.SettlementWiring;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SettlementHttpHandlerTest {
  private final SettlementHttpHandler handler = new SettlementHttpHandler(new SettlementWiring.ApplicationServices(
      request -> new SettlementPolicyResponse("v1", 10, "2026-12-01T00:00:00Z", false, ""),
      request -> new SettlementPolicyAcceptanceResponse(request.policyAccepted(), request.policyVersion()),
      request -> {
        assertEquals("seller-1", request.sellerId());
        return new SettlementPageResponse(List.of(new SettlementPageResponse.Item(
            "ENTRY#order#0", "order", "product", "v1", "10", "18000", "1800", "16200",
            "2026-12-05T00:00:00Z", "PENDING", null)),
            new SettlementPageResponse.Summary(null, null, null, null, null, null), "");
      },
      request -> new RecordSettlementPayoutResponse(true),
      request -> {}));

  @Test
  void sellerPageKeepsItsWireFormatAndUsesTheAuthenticatedSeller() throws Exception {
    var event = event("GET /settlements/me", "SELLER");
    event.setQueryStringParameters(Map.of("month", "2026-12", "sellerId", "another-seller"));
    var response = handler.handleRequest(event, null);
    assertEquals(200, response.getStatusCode());
    var data = JsonMapperFactory.defaultMapper().readTree(response.getBody()).path("data");
    assertEquals("18000", data.path("items").get(0).path("saleAmount").textValue());
    assertEquals("", data.path("nextCursor").textValue());
    assertEquals(0, data.path("summary").size());
    assertFalse(data.path("items").get(0).has("paidAt"));
  }

  @Test
  void acceptsTypedPolicyBodyAndRejectsSellerPayout() {
    var event = event("POST /settlements/policy/accept", "USER");
    event.setBody("{\"policyVersion\":\"v1\",\"policyAccepted\":true}");
    assertEquals(200, handler.handleRequest(event, null).getStatusCode());
    assertEquals(403, handler.handleRequest(event("POST /settlements/admin/payout", "SELLER"), null).getStatusCode());
  }

  private static APIGatewayV2HTTPEvent event(String route, String role) {
    var event = new APIGatewayV2HTTPEvent();
    event.setRouteKey(route);
    var jwt = new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
    jwt.setClaims(Map.of("sub", "seller-1", "role", role));
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setJwt(jwt);
    var context = new APIGatewayV2HTTPEvent.RequestContext();
    context.setAuthorizer(authorizer);
    event.setRequestContext(context);
    return event;
  }
}
