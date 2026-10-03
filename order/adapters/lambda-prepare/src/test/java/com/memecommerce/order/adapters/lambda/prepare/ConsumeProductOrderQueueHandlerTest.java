package com.memecommerce.order.adapters.lambda.prepare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ConsumeProductOrderQueueHandlerTest {
  private static final String FIRST = "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0";
  private static final String SECOND = "734d0b4c-7453-4d20-9d40-19369399012a";

  @Test
  void preparesProductOrdersAndRecordsResultsInMessageOrder() {
    PrepareOrderApplicationServiceV1 app = mock(PrepareOrderApplicationServiceV1.class);
    ProductOrderQueuePort queue = mock(ProductOrderQueuePort.class);
    when(queue.getStatus(any(), any()))
        .thenAnswer(
            call ->
                Optional.of(
                    new QueuedProductOrderStatus(call.getArgument(0), "QUEUED", null, null)));
    when(app.prepareLine(any()))
        .thenAnswer(
            call -> {
              PrepareOrderLineRequest request = call.getArgument(0);
              return PrepareOrderLineResponse.of(
                  "order-" + request.getIdempotencyKey(),
                  request.getIdempotencyKey(),
                  BigDecimal.TEN,
                  "PAYMENT_PENDING",
                  List.of());
            });
    SQSEvent event = new SQSEvent();
    event.setRecords(List.of(message(FIRST), message(SECOND)));

    new ConsumeProductOrderQueueHandler(app, queue).handleRequest(event, mock(Context.class));

    ArgumentCaptor<PrepareOrderLineRequest> prepared =
        ArgumentCaptor.forClass(PrepareOrderLineRequest.class);
    verify(app, times(2)).prepareLine(prepared.capture());
    assertEquals(
        List.of(FIRST, SECOND),
        prepared.getAllValues().stream().map(PrepareOrderLineRequest::getIdempotencyKey).toList());
    verify(queue).succeeded(FIRST, "buyer", "order-" + FIRST);
    verify(queue).succeeded(SECOND, "buyer", "order-" + SECOND);
  }

  @Test
  void retriesConflictThreeTimesThenRecordsFailureForDlq() {
    PrepareOrderApplicationServiceV1 app = mock(PrepareOrderApplicationServiceV1.class);
    ProductOrderQueuePort queue = mock(ProductOrderQueuePort.class);
    when(queue.getStatus(any(), any()))
        .thenReturn(Optional.of(new QueuedProductOrderStatus(FIRST, "QUEUED", null, null)));
    when(app.prepareLine(any())).thenThrow(new TestBusinessException("ORDER-022", 409));
    ConsumeProductOrderQueueHandler handler = new ConsumeProductOrderQueueHandler(app, queue);
    SQSEvent.SQSMessage message = message(FIRST);
    SQSEvent event = new SQSEvent();
    event.setRecords(List.of(message));

    for (int count = 1; count <= 3; count++) {
      message.setAttributes(Map.of("ApproximateReceiveCount", Integer.toString(count)));
      assertThrows(
          BusinessException.class, () -> handler.handleRequest(event, mock(Context.class)));
      verify(queue, never()).failed(any(), any(), any());
    }
    message.setAttributes(Map.of("ApproximateReceiveCount", "4"));
    assertThrows(BusinessException.class, () -> handler.handleRequest(event, mock(Context.class)));
    verify(queue).failed(FIRST, "buyer", "ORDER-022");
  }

  @Test
  void outOfStockIsFinalFailureWithoutRetry() {
    PrepareOrderApplicationServiceV1 app = mock(PrepareOrderApplicationServiceV1.class);
    ProductOrderQueuePort queue = mock(ProductOrderQueuePort.class);
    when(queue.getStatus(any(), any()))
        .thenReturn(Optional.of(new QueuedProductOrderStatus(FIRST, "QUEUED", null, null)));
    when(app.prepareLine(any())).thenThrow(new TestBusinessException("ORDER-052", 400));
    SQSEvent event = new SQSEvent();
    event.setRecords(List.of(message(FIRST)));

    new ConsumeProductOrderQueueHandler(app, queue).handleRequest(event, mock(Context.class));

    verify(queue).failed(FIRST, "buyer", "ORDER-052");
  }

  private static final class TestBusinessException extends BusinessException {
    private TestBusinessException(String code, int status) {
      super(code, "테스트 오류", status);
    }
  }

  private static SQSEvent.SQSMessage message(String requestId) {
    SQSEvent.SQSMessage message = new SQSEvent.SQSMessage();
    message.setBody(
        "{\"requestId\":\""
            + requestId
            + "\",\"orderedSub\":\"buyer\","
            + "\"productId\":\"product-a\",\"requestBody\":\"{\\\"items\\\":["
            + "{\\\"targetId\\\":\\\"product-a\\\",\\\"targetType\\\":\\\"PRODUCT\\\","
            + "\\\"unitPrice\\\":\\\"10\\\",\\\"quantity\\\":1}],"
            + "\\\"useProfileShippingInfo\\\":true}\"}");
    return message;
  }
}
