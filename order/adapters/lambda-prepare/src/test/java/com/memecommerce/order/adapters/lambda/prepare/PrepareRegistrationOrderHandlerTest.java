package com.memecommerce.order.adapters.lambda.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderResponse;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class PrepareRegistrationOrderHandlerTest {
  private static final String KEY = "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0";
  private final PrepareOrderApplicationServiceV1 applicationService = mock(PrepareOrderApplicationServiceV1.class);
  private final PrepareRegistrationOrderHandler handler = new PrepareRegistrationOrderHandler(applicationService);
  private final Context context = mock(Context.class);

  @ParameterizedTest
  @ValueSource(strings = {"MEME_EMOJI_REGISTRATION", "PROMOTION_REGISTRATION", "MEME-EMOJI-REGISTRATION", "PROMOTION-REGISTRATION"})
  void acceptsOnlyRegistrationTargetsAndConvertsInput(String type) {
    when(applicationService.prepare(any())).thenReturn(PrepareOrderResponse.of("order-1", type, KEY,
        "target-1", 1, BigDecimal.TEN, "PAYMENT_PENDING", "NEW", false, null));
    var response = handler.handleRequest(event(body(type)), context);
    assertEquals(200, response.getStatusCode());
    var input = ArgumentCaptor.forClass(PrepareOrderRequest.class);
    verify(applicationService).prepare(input.capture());
    assertEquals(type.replace('-', '_'), input.getValue().getTargetType());
    assertEquals("buyer", input.getValue().getOrderedSub());
    assertEquals(KEY, input.getValue().getIdempotencyKey());
    assertEquals(BigDecimal.TEN, input.getValue().getRequestedUnitPrice());
  }

  @ParameterizedTest
  @ValueSource(strings = {"PRODUCT", "EMOJI", "MEME_EMOJI", "PROMOTION", "UNKNOWN"})
  void rejectsNonRegistrationOrdersBeforeApp(String type) {
    assertEquals(400, handler.handleRequest(event(body(type)), context).getStatusCode());
    verifyNoInteractions(applicationService);
  }

  @ParameterizedTest
  @ValueSource(strings = {"{broken", "null", "{}"})
  void invalidBodyIsBadRequest(String body) {
    assertEquals(400, handler.handleRequest(event(body), context).getStatusCode());
    verifyNoInteractions(applicationService);
  }

  @Test
  void requiresAuthenticationAndValidIdempotencyKey() {
    var missingAuth = event(body("PROMOTION_REGISTRATION"));
    missingAuth.setRequestContext(null);
    assertEquals(403, handler.handleRequest(missingAuth, context).getStatusCode());
    var invalidKey = event(body("PROMOTION_REGISTRATION"));
    invalidKey.setHeaders(Map.of("Idempotency-Key", "invalid"));
    assertEquals(400, handler.handleRequest(invalidKey, context).getStatusCode());
    verifyNoInteractions(applicationService);
  }

  static APIGatewayV2HTTPEvent event(String body) {
    var event = new APIGatewayV2HTTPEvent();
    event.setBody(body);
    event.setHeaders(Map.of("Idempotency-Key", KEY));
    var jwt = new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
    jwt.setClaims(Map.of("sub", "buyer"));
    var auth = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    auth.setJwt(jwt);
    var requestContext = new APIGatewayV2HTTPEvent.RequestContext();
    requestContext.setAuthorizer(auth);
    event.setRequestContext(requestContext);
    return event;
  }

  private static String body(String type) {
    return "{\"targetId\":\"target-1\",\"targetType\":\"" + type
        + "\",\"price\":\"10\",\"quantity\":1,\"overwriteExisting\":false,\"useProfileShippingInfo\":false}";
  }
}
