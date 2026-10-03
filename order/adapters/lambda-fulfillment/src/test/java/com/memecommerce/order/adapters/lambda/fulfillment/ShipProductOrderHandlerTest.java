package com.memecommerce.order.adapters.lambda.fulfillment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.order.port.fulfillment.service.FulfillmentOrderServiceV1;
import com.memecommerce.order.port.fulfillment.usecase.command.ShipProductOrderCommand;
import com.memecommerce.order.port.fulfillment.usecase.result.FulfillmentOrderResult;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ShipProductOrderHandlerTest {
  @Test
  void ship_sellerRequest_passesOrderAndIdempotencyKeyToService() {
    FulfillmentOrderServiceV1 service = mock(FulfillmentOrderServiceV1.class);
    when(service.ship(any())).thenReturn(new FulfillmentOrderResult("order-1", "SHIPPING"));
    Context context = mock(Context.class);
    when(context.getAwsRequestId()).thenReturn("request-1");

    APIGatewayV2HTTPResponse response =
        new ShipProductOrderHandler(service)
            .handleRequest(event("ROLE_SELLER", "ship-request-1"), context);

    assertEquals(200, response.getStatusCode());
    ArgumentCaptor<ShipProductOrderCommand> captor =
        ArgumentCaptor.forClass(ShipProductOrderCommand.class);
    verify(service).ship(captor.capture());
    assertEquals("order-1", captor.getValue().getOrderId());
    assertEquals("seller-1", captor.getValue().getSellerSub());
    assertEquals("ship-request-1", captor.getValue().getIdempotencyKey());
  }

  @Test
  void ship_nonSellerRole_isForbiddenWithoutCallingService() {
    FulfillmentOrderServiceV1 service = mock(FulfillmentOrderServiceV1.class);
    Context context = mock(Context.class);

    APIGatewayV2HTTPResponse response =
        new ShipProductOrderHandler(service)
            .handleRequest(event("ROLE_USER", "ship-request-1"), context);

    assertEquals(403, response.getStatusCode());
    verify(service, never()).ship(any());
  }

  private static APIGatewayV2HTTPEvent event(String role, String idempotencyKey) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setPathParameters(Map.of("orderId", "order-1"));
    event.setHeaders(Map.of("Idempotency-Key", idempotencyKey));
    APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT jwt =
        new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
    jwt.setClaims(Map.of("sub", "seller-1", "role", role));
    APIGatewayV2HTTPEvent.RequestContext.Authorizer authorizer =
        new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setJwt(jwt);
    APIGatewayV2HTTPEvent.RequestContext requestContext =
        new APIGatewayV2HTTPEvent.RequestContext();
    requestContext.setAuthorizer(authorizer);
    event.setRequestContext(requestContext);
    return event;
  }
}
