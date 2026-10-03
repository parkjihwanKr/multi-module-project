package com.memecommerce.order.adapters.lambda.delivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.order.port.delivery.service.ConfirmProductOrderReceiptServiceV1;
import com.memecommerce.order.port.delivery.usecase.command.ConfirmProductOrderReceiptCommand;
import com.memecommerce.order.port.delivery.usecase.result.ConfirmProductOrderReceiptResult;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ConfirmProductOrderReceiptHandlerTest {
  @Test
  void confirm_passesBuyerOrderAndIdempotencyKeyToDeliveryService() {
    ConfirmProductOrderReceiptServiceV1 service = mock(ConfirmProductOrderReceiptServiceV1.class);
    when(service.confirm(any()))
        .thenReturn(new ConfirmProductOrderReceiptResult("order-1", "CONFIRMED"));
    Context context = mock(Context.class);
    when(context.getAwsRequestId()).thenReturn("request-1");

    APIGatewayV2HTTPResponse response =
        new ConfirmProductOrderReceiptHandler(service)
            .handleRequest(event("buyer-1", "receipt-confirm-1"), context);

    assertEquals(200, response.getStatusCode());
    ArgumentCaptor<ConfirmProductOrderReceiptCommand> captor =
        ArgumentCaptor.forClass(ConfirmProductOrderReceiptCommand.class);
    verify(service).confirm(captor.capture());
    assertEquals("order-1", captor.getValue().orderId());
    assertEquals("buyer-1", captor.getValue().orderedSub());
    assertEquals("receipt-confirm-1", captor.getValue().idempotencyKey());
  }

  @Test
  void confirm_missingSub_isForbiddenWithoutCallingService() {
    ConfirmProductOrderReceiptServiceV1 service = mock(ConfirmProductOrderReceiptServiceV1.class);
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setPathParameters(Map.of("orderId", "order-1"));
    event.setHeaders(Map.of("Idempotency-Key", "receipt-confirm-1"));

    APIGatewayV2HTTPResponse response =
        new ConfirmProductOrderReceiptHandler(service).handleRequest(event, mock(Context.class));

    assertEquals(403, response.getStatusCode());
    verify(service, never()).confirm(any());
  }

  private static APIGatewayV2HTTPEvent event(String sub, String idempotencyKey) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setPathParameters(Map.of("orderId", "order-1"));
    event.setHeaders(Map.of("Idempotency-Key", idempotencyKey));
    APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT jwt =
        new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
    jwt.setClaims(Map.of("sub", sub));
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
