package com.memecommerce.order.adapters.lambda.delivery.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.order.port.delivery.service.CompleteProductOrderServiceV1;
import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.CompleteProductOrderResult;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CompleteProductOrderHandlerTest {
  @Test
  void complete_passesWebhookOrderAndIdempotencyKeyToDeliveryService() {
    CompleteProductOrderServiceV1 service = mock(CompleteProductOrderServiceV1.class);
    when(service.complete(any()))
        .thenReturn(new CompleteProductOrderResult("order-1", "COMPLETED"));
    Context context = mock(Context.class);
    when(context.getAwsRequestId()).thenReturn("request-1");

    APIGatewayV2HTTPResponse response =
        new CompleteProductOrderHandler(service)
            .handleRequest(event("delivery-completed-1"), context);

    assertEquals(200, response.getStatusCode());
    ArgumentCaptor<CompleteProductOrderCommand> captor =
        ArgumentCaptor.forClass(CompleteProductOrderCommand.class);
    verify(service).complete(captor.capture());
    assertEquals("order-1", captor.getValue().getOrderId());
    assertEquals("delivery-completed-1", captor.getValue().getIdempotencyKey());
    assertEquals("04", captor.getValue().getCarrierCode());
    assertEquals("123456789012", captor.getValue().getTrackingNumber());
    assertEquals("sweet-evt-0001", captor.getValue().getProviderEventId());
  }

  @Test
  void complete_withoutOrderId_returnsBadRequest() {
    CompleteProductOrderServiceV1 service = mock(CompleteProductOrderServiceV1.class);
    Context context = mock(Context.class);

    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setHeaders(Map.of("Idempotency-Key", "delivery-completed-1"));
    event.setBody(body());
    APIGatewayV2HTTPResponse response =
        new CompleteProductOrderHandler(service).handleRequest(event, context);

    assertEquals(400, response.getStatusCode());
  }

  private static APIGatewayV2HTTPEvent event(String idempotencyKey) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setPathParameters(Map.of("orderId", "order-1"));
    event.setHeaders(Map.of("Idempotency-Key", idempotencyKey));
    event.setBody(body());
    return event;
  }

  private static String body() {
    return "{\"carrierCode\":\"04\",\"trackingNumber\":\"123456789012\","
        + "\"providerEventId\":\"sweet-evt-0001\",\"occurredAt\":\"2026-09-23T00:00:00Z\"}";
  }
}
