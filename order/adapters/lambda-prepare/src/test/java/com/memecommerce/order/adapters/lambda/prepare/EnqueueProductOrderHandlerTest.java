package com.memecommerce.order.adapters.lambda.prepare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EnqueueProductOrderHandlerTest {
  private static final String KEY = "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0";
  private final ProductOrderQueuePort queue = mock(ProductOrderQueuePort.class);
  private final Context context = mock(Context.class);
  private final EnqueueProductOrderHandler handler = new EnqueueProductOrderHandler(new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue,
        () -> org.mockito.Mockito.mock(com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1.class),
        new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
            com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())));

  @Test
  void acceptsOneProductOrderAndReturnsRequestId() {
    when(context.getAwsRequestId()).thenReturn("lambda-request");
    when(queue.enqueue(any())).thenReturn(new QueuedProductOrderStatus(KEY, "QUEUED", null, null));

    var response = handler.handleRequest(event("PRODUCT"), context);

    assertEquals(202, response.getStatusCode());
    assertTrue(response.getBody().contains("\"statusCode\":202"));
    assertTrue(response.getBody().contains(KEY));
    ArgumentCaptor<QueuedProductOrder> captured = ArgumentCaptor.forClass(QueuedProductOrder.class);
    verify(queue).enqueue(captured.capture());
    assertEquals("product-a", captured.getValue().productId());
    assertEquals("buyer", captured.getValue().orderedSub());
  }

  @Test
  void rejectsDigitalOrderFromProductQueue() {
    assertEquals(400, handler.handleRequest(event("EMOJI"), context).getStatusCode());
    verifyNoInteractions(queue);
  }

  private static APIGatewayV2HTTPEvent event(String type) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setBody(
        "{\"items\":[{\"targetId\":\"product-a\",\"targetType\":\""
            + type
            + "\",\"unitPrice\":\"100\",\"quantity\":1}],\"useProfileShippingInfo\":true}");
    event.setHeaders(Map.of("Idempotency-Key", KEY));
    APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT jwt =
        new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
    jwt.setClaims(Map.of("sub", "buyer"));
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
