package com.memecommerce.payment.adapters.lambda.burst.confirm;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.payment.contract.app.ConfirmOrderPaymentApplicationServiceV1;
import com.memecommerce.payment.contract.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.payment.contract.usecase.response.ConfirmOrderPaymentResponse;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class BurstConfirmPaymentHandlerV2Test {
  private static final String KEY = "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0";
  private static final String BODY = "{\"orderId\":\"order-1\",\"providerCode\":\"TOSS\",\"paymentKey\":\"provider-key-1\"}";
  private final ConfirmOrderPaymentApplicationServiceV1 app = mock(ConfirmOrderPaymentApplicationServiceV1.class);
  private final Context context = mock(Context.class);
  private final BurstConfirmPaymentHandlerV2 handler = new BurstConfirmPaymentHandlerV2(app);

  @Test
  void forwardsAuthenticatedOrderAndIdempotencyKeyAndReturnsServerAmount() {
    when(context.getAwsRequestId()).thenReturn("request-1");
    when(app.confirmOrder(any())).thenReturn(response());
    var result = handler.handleRequest(event("buyer", KEY, BODY), context);
    assertEquals(200, result.getStatusCode());
    assertTrue(result.getBody().contains("payment-1"));
    assertTrue(result.getBody().contains("12900"));
    var captor = ArgumentCaptor.forClass(ConfirmOrderPaymentRequest.class);
    verify(app).confirmOrder(captor.capture());
    assertEquals("buyer", captor.getValue().getSub());
    assertEquals("order-1", captor.getValue().getOrderId());
    assertEquals(KEY, captor.getValue().getIdempotencyKey());
    assertEquals("KRW", captor.getValue().getCurrency());
  }

  @Test
  void rejectsUnauthenticatedRequestBeforeApproval() {
    assertEquals(403, handler.handleRequest(event("", KEY, BODY), context).getStatusCode());
    verifyNoInteractions(app);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "bad#key!"})
  void rejectsInvalidIdempotencyKeyBeforeApproval(String key) {
    assertEquals(400, handler.handleRequest(event("buyer", key, BODY), context).getStatusCode());
    verifyNoInteractions(app);
  }

  @ParameterizedTest
  @ValueSource(strings = {"null", "{", "{}", "{\"orderId\":\"order-1\",\"providerCode\":\"TOSS\"}"})
  void rejectsInvalidBodyBeforeApproval(String body) {
    assertEquals(400, handler.handleRequest(event("buyer", KEY, body), context).getStatusCode());
    verifyNoInteractions(app);
  }

  @Test
  void exposesBusinessConflictStatus() {
    BusinessException conflict = mock(BusinessException.class);
    when(conflict.getErrorCode()).thenReturn("PAYMENT-011");
    when(conflict.getStatus()).thenReturn(409);
    when(conflict.getMessage()).thenReturn("결제 처리 중 동시성 충돌이 발생했습니다.");
    when(app.confirmOrder(any())).thenThrow(conflict);
    assertEquals(409, handler.handleRequest(event("buyer", KEY, BODY), context).getStatusCode());
  }

  @Test
  void returnsServerErrorWhenApprovalPersistenceFailsAndKeepsRetryKey() {
    when(context.getLogger()).thenReturn(mock(LambdaLogger.class));
    when(app.confirmOrder(any())).thenThrow(new IllegalStateException("DDB unavailable")).thenReturn(response());
    assertEquals(500, handler.handleRequest(event("buyer", KEY, BODY), context).getStatusCode());
    assertEquals(200, handler.handleRequest(event("buyer", KEY, BODY), context).getStatusCode());
    var captor = ArgumentCaptor.forClass(ConfirmOrderPaymentRequest.class);
    verify(app, times(2)).confirmOrder(captor.capture());
    assertTrue(captor.getAllValues().stream().allMatch(request -> KEY.equals(request.getIdempotencyKey())));
  }

  private static ConfirmOrderPaymentResponse response() {
    return ConfirmOrderPaymentResponse.of("payment-1", "order-1", "order-1", KEY,
        BigDecimal.valueOf(12900), "KRW", "TOSS", "provider-key-1", "CARD", "PENDING", "DONE", "PAYMENT_CONFIRMING", null);
  }

  private static APIGatewayV2HTTPEvent event(String sub, String key, String body) {
    var event = new APIGatewayV2HTTPEvent();
    event.setBody(body);
    event.setHeaders(Map.of("iDeMpOtEnCy-KeY", key));
    var jwt = new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
    jwt.setClaims(Map.of("sub", sub));
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setJwt(jwt);
    var requestContext = new APIGatewayV2HTTPEvent.RequestContext();
    requestContext.setAuthorizer(authorizer);
    event.setRequestContext(requestContext);
    return event;
  }
}
