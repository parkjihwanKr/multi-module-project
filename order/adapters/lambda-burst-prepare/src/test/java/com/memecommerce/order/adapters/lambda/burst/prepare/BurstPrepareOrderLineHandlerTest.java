package com.memecommerce.order.adapters.lambda.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.common.contract.retry.RetryDeferredException;
import com.memecommerce.order.contract.app.BurstPrepareEmojiItemOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.BurstPrepareProductOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrderStatus;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class BurstPrepareOrderLineHandlerTest {
  static final String KEY = "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0";
  final BurstPrepareEmojiItemOrderApplicationServiceV1 app =
      mock(BurstPrepareEmojiItemOrderApplicationServiceV1.class);
  final BurstPrepareProductOrderApplicationServiceV1 products =
      mock(BurstPrepareProductOrderApplicationServiceV1.class);
  final BurstPrepareOrderLineHandler handler = new BurstPrepareOrderLineHandler(products, app);

  @ParameterizedTest
  @ValueSource(strings = {"EMOJI", "MEME_EMOJI"})
  void acceptsBothDigitalTypesWithoutShippingOrInventoryFields(String type) {
    when(app.enqueue(any())).thenReturn(new QueuedEmojiItemOrderStatus(KEY, "QUEUED", null, null));
    var response = handler.handleRequest(event(type, "1"), null);
    assertEquals(202, response.getStatusCode());
    var input = ArgumentCaptor.forClass(PrepareOrderLineRequest.class);
    verify(app).enqueue(input.capture());
    var request = input.getValue();
    assertEquals("buyer", request.getOrderedSub());
    assertEquals(KEY, request.getIdempotencyKey());
    assertEquals(type, request.getItems().get(0).getTargetType());
    assertEquals("item-a", request.getItems().get(0).getTargetId());
    assertFalse(request.getUseProfileShippingInfo());
    assertTrue(request.getRequestBody().contains(type));
    verify(app, never()).prepare(any());
    verifyNoInteractions(products);
  }

  @ParameterizedTest
  @ValueSource(strings = {"PRODUCT", "MEME_EMOJI_REGISTRATION", "", "UNKNOWN"})
  void rejectsUnsupportedTypeBeforeEnqueue(String type) {
    assertEquals(400, handler.handleRequest(event(type, "1"), null).getStatusCode());
    verifyNoInteractions(app);
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "2", "-1", "null"})
  void rejectsQuantityOtherThanOne(String quantity) {
    assertEquals(400, handler.handleRequest(event("EMOJI", quantity), null).getStatusCode());
    verifyNoInteractions(app);
  }

  @Test
  void rejectsMissingTypeAndInvalidPriceAndUnauthenticatedRequests() {
    var missing = event("EMOJI", "1");
    missing.setBody(missing.getBody().replace("\"targetType\":\"EMOJI\",", ""));
    assertEquals(400, handler.handleRequest(missing, null).getStatusCode());
    var invalidPrice = event("EMOJI", "1");
    invalidPrice.setBody(invalidPrice.getBody().replace("\"100\"", "\"invalid\""));
    assertEquals(400, handler.handleRequest(invalidPrice, null).getStatusCode());
    var unauthenticated = event("EMOJI", "1");
    unauthenticated.getRequestContext().getAuthorizer().getJwt().setClaims(Map.of());
    assertEquals(403, handler.handleRequest(unauthenticated, null).getStatusCode());
    verifyNoInteractions(app);
  }

  @Test
  void reportsPendingPublishAndDeferredRetry() {
    when(app.enqueue(any())).thenReturn(new QueuedEmojiItemOrderStatus(KEY, "SUBMITTING", null, null));
    assertEquals(409, handler.handleRequest(event("EMOJI", "1"), null).getStatusCode());
    when(app.enqueue(any())).thenThrow(new RetryDeferredException(Instant.now().plusSeconds(60)));
    assertEquals(503, handler.handleRequest(event("MEME_EMOJI", "1"), null).getStatusCode());
  }

  @Test
  void statusLookupIsScopedToAuthenticatedBuyer() {
    when(app.getStatus(KEY, "buyer")).thenReturn(Optional.empty());
    var event = event("EMOJI", "1");
    event.setPathParameters(Map.of("id", KEY));
    assertEquals(404, new GetQueuedBurstOrderHandler(products, app).handleRequest(event, null).getStatusCode());
    verify(app).getStatus(KEY, "buyer");
    verify(products).getStatus(KEY, "buyer");
  }

  @Test
  void acceptsProductsOnTheSameEndpointWithAGenericTargetId() {
    when(products.enqueue(any())).thenReturn(new QueuedProductOrderStatus(KEY, "QUEUED", null, null));
    var event = event("PRODUCT", "2");
    event.setBody(event.getBody().replace("emojiItemId", "targetId")
        .replace("{", "{\"useProfileShippingInfo\":true,"));
    assertEquals(202, handler.handleRequest(event, null).getStatusCode());
    var input = ArgumentCaptor.forClass(PrepareOrderLineRequest.class);
    verify(products).enqueue(input.capture());
    assertEquals("item-a", input.getValue().getItems().get(0).getTargetId());
    assertEquals("PRODUCT", input.getValue().getItems().get(0).getTargetType());
    assertTrue(input.getValue().getUseProfileShippingInfo());
    verifyNoInteractions(app);
  }

  @Test
  void queueStatusRejectsAnIdThatMatchesBothQueues() {
    var event = event("PRODUCT", "1");
    event.setPathParameters(Map.of("id", KEY));
    when(products.getStatus(KEY, "buyer"))
        .thenReturn(Optional.of(new QueuedProductOrderStatus(KEY, "QUEUED", null, null)));
    when(app.getStatus(KEY, "buyer"))
        .thenReturn(Optional.of(new QueuedEmojiItemOrderStatus(KEY, "QUEUED", null, null)));
    assertEquals(409, new GetQueuedBurstOrderHandler(products, app)
        .handleRequest(event, null).getStatusCode());
  }

  static APIGatewayV2HTTPEvent event(String type, String quantity) {
    var event = new APIGatewayV2HTTPEvent();
    event.setBody("{\"emojiItemId\":\"item-a\",\"targetType\":\"" + type
        + "\",\"unitPrice\":\"100\",\"quantity\":" + quantity + "}");
    event.setHeaders(Map.of("Idempotency-Key", KEY));
    var jwt = new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
    jwt.setClaims(Map.of("sub", "buyer"));
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setJwt(jwt);
    var context = new APIGatewayV2HTTPEvent.RequestContext();
    context.setAuthorizer(authorizer);
    event.setRequestContext(context);
    return event;
  }
}
