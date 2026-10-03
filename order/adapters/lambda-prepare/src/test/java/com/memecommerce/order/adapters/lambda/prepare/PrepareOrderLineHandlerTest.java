package com.memecommerce.order.adapters.lambda.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PrepareOrderLineHandlerTest {
  private final PrepareOrderApplicationServiceV1 app = mock(PrepareOrderApplicationServiceV1.class);
  private final Context context = mock(Context.class);
  private final PrepareOrderLineHandler handler = new PrepareOrderLineHandler(app);

  @Test
  void mixedLineOrderPassesEveryItemAndShippingFieldsToApplication() {
    when(context.getAwsRequestId()).thenReturn("request-1");
    when(app.prepareLine(any()))
        .thenReturn(
            PrepareOrderLineResponse.of(
                "order-1", "key", new BigDecimal("500"), "PAYMENT_PENDING", List.of()));

    var result =
        handler.handleRequest(
            event(
                "["
                    + item("product-a", "PRODUCT", 2)
                    + ","
                    + item("emoji-a", "EMOJI", 1)
                    + ","
                    + item("meme-a", "MEME_EMOJI", 1)
                    + "]"),
            context);

    assertEquals(200, result.getStatusCode());
    assertTrue(result.getBody().contains("order-1"));
    ArgumentCaptor<PrepareOrderLineRequest> captor =
        ArgumentCaptor.forClass(PrepareOrderLineRequest.class);
    verify(app).prepareLine(captor.capture());
    var request = captor.getValue();
    assertEquals("buyer", request.getOrderedSub());
    assertEquals(3, request.getItems().size());
    assertEquals(
        List.of("PRODUCT", "EMOJI", "MEME_EMOJI"),
        request.getItems().stream().map(PrepareOrderLineRequest.Item::getTargetType).toList());
    assertEquals("서울", request.getRecipientAddress());
  }

  @Test
  void registrationTypesCannotBeMixedOrPreparedAsLineOrders() {
    for (String type : List.of("PROMOTION_REGISTRATION", "MEME_EMOJI_REGISTRATION")) {
      var result =
          handler.handleRequest(
              event(
                  "["
                      + item("product-a", "PRODUCT", 1)
                      + ","
                      + item("registration", type, 1)
                      + "]"),
              context);
      assertEquals(400, result.getStatusCode(), type);
    }
    var both =
        handler.handleRequest(
            event(
                "["
                    + item("promotion", "PROMOTION_REGISTRATION", 1)
                    + ","
                    + item("meme-registration", "MEME_EMOJI_REGISTRATION", 1)
                    + "]"),
            context);
    assertEquals(400, both.getStatusCode());
    verify(app, never()).prepareLine(any());
  }

  private static String item(String id, String type, long quantity) {
    return "{\"targetId\":\""
        + id
        + "\",\"targetType\":\""
        + type
        + "\",\"unitPrice\":\"100\",\"quantity\":"
        + quantity
        + "}";
  }

  private static APIGatewayV2HTTPEvent event(String items) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setBody(
        "{\"items\":"
            + items
            + ",\"useProfileShippingInfo\":false,"
            + "\"recipientName\":\"수령인\",\"recipientPhoneNumber\":\"010-1234-5678\","
            + "\"recipientAddress\":\"서울\"}");
    event.setHeaders(Map.of("Idempotency-Key", "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0"));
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
