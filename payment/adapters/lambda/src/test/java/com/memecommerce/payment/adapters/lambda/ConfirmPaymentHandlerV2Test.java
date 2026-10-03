package com.memecommerce.payment.adapters.lambda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.payment.contract.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmOrderPaymentResponse;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ConfirmPaymentHandlerV2Test {
  private final PaymentApplicationServiceV1 app = mock(PaymentApplicationServiceV1.class);
  private final Context context = mock(Context.class);
  private final ConfirmPaymentHandlerV2 handler = new ConfirmPaymentHandlerV2(app);

  @Test
  void confirmsAggregateOrderWithoutClientAmountOrItemType() {
    when(context.getAwsRequestId()).thenReturn("request-1");
    when(app.confirmOrder(any()))
        .thenReturn(
            ConfirmOrderPaymentResponse.of(
                "payment-1",
                "order-1",
                "order-1",
                "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0",
                BigDecimal.valueOf(12900),
                "KRW",
                "TOSS",
                "provider-key-1",
                "CARD",
                "PENDING",
                "DONE",
                "PAYMENT_CONFIRMING",
                null));

    var response =
        handler.handleRequest(
            event(
                "buyer",
                "{\"orderId\":\"order-1\","
                    + "\"providerCode\":\"TOSS\",\"paymentKey\":\"provider-key-1\"}"),
            context);

    assertEquals(200, response.getStatusCode());
    assertTrue(response.getBody().contains("payment-1"));
    ArgumentCaptor<ConfirmOrderPaymentRequest> captor =
        ArgumentCaptor.forClass(ConfirmOrderPaymentRequest.class);
    verify(app).confirmOrder(captor.capture());
    assertEquals("order-1", captor.getValue().getOrderId());
    assertEquals("buyer", captor.getValue().getSub());
    assertEquals("KRW", captor.getValue().getCurrency());
  }

  @Test
  void rejectsMissingOrderIdBeforeCallingApplication() {
    var response =
        handler.handleRequest(
            event("buyer", "{\"providerCode\":\"TOSS\"," + "\"paymentKey\":\"provider-key-1\"}"),
            context);
    assertEquals(400, response.getStatusCode());
    verify(app, never()).confirmOrder(any());
  }

  private static APIGatewayV2HTTPEvent event(String sub, String body) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setBody(body);
    event.setHeaders(Map.of("Idempotency-Key", "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0"));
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
