package com.memecommerce.order.adapters.lambda.prepare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PrepareOrderLineQueueRoutingTest {
  @Test
  void singleProductOnExistingV2RouteUsesQueueInsteadOfSynchronousPrepare() {
    String key = "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0";
    PrepareOrderApplicationServiceV1 app = mock(PrepareOrderApplicationServiceV1.class);
    ProductOrderQueuePort queue = mock(ProductOrderQueuePort.class);
    when(queue.enqueue(any())).thenReturn(new QueuedProductOrderStatus(key, "QUEUED", null, null));
    Context context = mock(Context.class);
    when(context.getAwsRequestId()).thenReturn("lambda-request");
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setBody(
        "{\"items\":[{\"targetId\":\"product-a\",\"targetType\":\"PRODUCT\","
            + "\"unitPrice\":\"100\",\"quantity\":1}],\"useProfileShippingInfo\":true}");
    event.setHeaders(Map.of("Idempotency-Key", key));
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

    assertEquals(
        202,
        new PrepareOrderLineHandler(app, () -> new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue,
        () -> org.mockito.Mockito.mock(com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1.class),
        new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
            com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())))
            .handleRequest(event, context)
            .getStatusCode());
    verify(queue).enqueue(any());
    verify(app, never()).prepareLine(any());
  }
}
