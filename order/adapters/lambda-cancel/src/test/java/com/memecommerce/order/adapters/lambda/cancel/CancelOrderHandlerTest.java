package com.memecommerce.order.adapters.lambda.cancel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.order.contract.app.CancelUnpaidOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.CancelOrderRequest;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CancelOrderHandlerTest {
  private CancelUnpaidOrderApplicationServiceV1 applicationService;
  private Context context;
  private CancelOrderHandler handler;

  @BeforeEach
  void setUp() {
    applicationService = mock(CancelUnpaidOrderApplicationServiceV1.class);
    context = mock(Context.class);
    when(context.getAwsRequestId()).thenReturn("request-1");
    handler = new CancelOrderHandler(applicationService);
  }

  @Test
  void cancel_validRequest_convertsRequestAndReturnsOk() {
    when(applicationService.cancel(any())).thenReturn(response());

    APIGatewayV2HTTPResponse result = handler.handleRequest(validEvent(), context);

    assertEquals(200, result.getStatusCode());
    assertTrue(result.getBody().contains("CANCELED"));
    ArgumentCaptor<CancelOrderRequest> captor = ArgumentCaptor.forClass(CancelOrderRequest.class);
    verify(applicationService).cancel(captor.capture());
    CancelOrderRequest request = captor.getValue();
    assertEquals("user-1", request.getOrderedSub());
    assertEquals("order-1", request.getId());
    assertEquals("PRODUCT", request.getTargetType());
    assertEquals("target-1", request.getTargetId());
    assertEquals("cancel-key-1", request.getIdempotencyKey());
    assertEquals("CUSTOMER_REQUEST", request.getReasonCode());
  }

  @Test
  void cancel_missingSub_returnsForbiddenWithoutCallingService() {
    APIGatewayV2HTTPResponse result =
        handler.handleRequest(event(null, Map.of("id", "order-1"), validBody()), context);

    assertEquals(403, result.getStatusCode());
    verify(applicationService, never()).cancel(any());
  }

  @Test
  void cancel_missingOrderId_returnsBadRequestWithoutCallingService() {
    APIGatewayV2HTTPResponse result =
        handler.handleRequest(event("user-1", Map.of(), validBody()), context);

    assertEquals(400, result.getStatusCode());
    verify(applicationService, never()).cancel(any());
  }

  @Test
  void cancel_malformedJson_returnsBadRequestWithoutCallingService() {
    APIGatewayV2HTTPResponse result =
        handler.handleRequest(event("user-1", Map.of("id", "order-1"), "{"), context);

    assertEquals(400, result.getStatusCode());
    verify(applicationService, never()).cancel(any());
  }

  @Test
  void cancel_invalidDto_returnsBadRequestWithoutCallingService() {
    APIGatewayV2HTTPResponse result =
        handler.handleRequest(
            event("user-1", Map.of("id", "order-1"), "{\"targetType\":\"PRODUCT\"}"), context);

    assertEquals(400, result.getStatusCode());
    verify(applicationService, never()).cancel(any());
  }

  @Test
  void cancel_unexpectedServiceFailureReturnsServerError() {
    when(applicationService.cancel(any())).thenThrow(new IllegalStateException("cannot cancel"));

    APIGatewayV2HTTPResponse result = handler.handleRequest(validEvent(), context);

    assertEquals(500, result.getStatusCode());
    assertFalse(result.getBody().contains("cannot cancel"));
  }

  @Test
  void cancel_domainNotFoundKeepsItsHttpStatusAndErrorCode() {
    when(applicationService.cancel(any()))
        .thenThrow(
            new com.memecommerce.order.domain.exception.OrderCustomException(
                com.memecommerce.order.domain.exception.OrderExceptionCode.NOT_FOUND));

    var result = handler.handleRequest(validEvent(), context);

    assertEquals(404, result.getStatusCode());
    assertTrue(
        result
            .getBody()
            .contains(
                com.memecommerce.order.domain.exception.OrderExceptionCode.NOT_FOUND
                    .getErrorCode()));
  }

  private APIGatewayV2HTTPEvent validEvent() {
    return event("user-1", Map.of("id", "order-1"), validBody());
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
    return "{\"targetId\":\"target-1\",\"targetType\":\"PRODUCT\",\"idempotencyKey\":\"cancel-key-1\",\"reasonCode\":\"CUSTOMER_REQUEST\",\"reason\":\"changed"
               + " my mind\"}";
  }

  private CancelOrderResponse response() {
    return CancelOrderResponse.of(
        "order-1", "PRODUCT", "target-1", 2L, "seller-1", "user-1", "cancel-key-1", "CANCELED");
  }
}
