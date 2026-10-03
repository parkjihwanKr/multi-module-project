package com.memecommerce.order.adapters.lambda.refund;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.contract.app.RefundOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.contract.usecase.response.RefundOrderResponse;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RefundOrderHandlerTest {
  private RefundOrderApplicationServiceV1 applicationService;
  private Context context;
  private RefundOrderHandler handler;

  @BeforeEach
  void setUp() {
    applicationService = mock(RefundOrderApplicationServiceV1.class);
    context = mock(Context.class);
    when(context.getAwsRequestId()).thenReturn("request-1");
    handler = new RefundOrderHandler(applicationService);
  }

  @Test
  void refund_validRequest_convertsInputAndReturnsOk() {
    when(applicationService.refund(any()))
        .thenReturn(
            RefundOrderResponse.of(
                "order-1", "PRODUCT", "target-1", "refund-key-1", "REFUND_REQUESTED"));

    APIGatewayV2HTTPResponse result = handler.handleRequest(validEvent(), context);

    assertEquals(200, result.getStatusCode());
    assertTrue(result.getBody().contains("REFUND_REQUESTED"));
    ArgumentCaptor<RefundOrderRequest> captor = ArgumentCaptor.forClass(RefundOrderRequest.class);
    verify(applicationService).refund(captor.capture());
    RefundOrderRequest request = captor.getValue();
    assertEquals("user-1", request.getSub());
    assertEquals("order-1", request.getOrderId());
    assertEquals("PRODUCT", request.getTargetType());
    assertEquals("target-1", request.getTargetId());
    assertEquals("refund-key-1", request.getIdempotencyKey());
  }

  @Test
  void refund_missingSub_returnsForbiddenWithoutCallingService() {
    APIGatewayV2HTTPResponse result =
        handler.handleRequest(event(null, Map.of("orderId", "order-1"), validBody()), context);

    assertEquals(403, result.getStatusCode());
    verify(applicationService, never()).refund(any());
  }

  @Test
  void refund_missingOrderId_returnsBadRequestWithoutCallingService() {
    APIGatewayV2HTTPResponse result =
        handler.handleRequest(event("user-1", Map.of(), validBody()), context);

    assertEquals(400, result.getStatusCode());
    verify(applicationService, never()).refund(any());
  }

  @Test
  void refund_invalidDto_returnsBadRequestWithoutCallingService() {
    APIGatewayV2HTTPResponse result =
        handler.handleRequest(
            event("user-1", Map.of("orderId", "order-1"), "{\"targetType\":\"PRODUCT\"}"), context);

    assertEquals(400, result.getStatusCode());
    verify(applicationService, never()).refund(any());
  }

  @Test
  void refund_domainForbidden_returnsDomainHttpStatus() {
    BusinessException exception = mock(BusinessException.class);
    when(exception.getStatus()).thenReturn(403);
    when(exception.getErrorCode()).thenReturn("ORDER-037");
    when(exception.getMessage()).thenReturn("환불할 수 없는 주문 상품 상태입니다.");
    when(applicationService.refund(any())).thenThrow(exception);

    APIGatewayV2HTTPResponse result = handler.handleRequest(validEvent(), context);

    assertEquals(403, result.getStatusCode());
    assertTrue(result.getBody().contains("ORDER-037"));
  }

  private APIGatewayV2HTTPEvent validEvent() {
    return event("user-1", Map.of("orderId", "order-1"), validBody());
  }

  private APIGatewayV2HTTPEvent event(String sub, Map<String, String> pathParameters, String body) {
    APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
    event.setPathParameters(pathParameters);
    event.setBody(body);
    if (sub != null) {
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
    }
    return event;
  }

  private String validBody() {
    return "{\"targetType\":\"PRODUCT\",\"targetId\":\"target-1\",\"idempotencyKey\":\"refund-key-1\",\"paymentKey\":\"payment-1\",\"reasonCode\":\"CUSTOMER_REQUEST\"}";
  }
}
