package com.memecommerce.order.adapters.lambda.prepare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper()))).handleRequest(event, mock(Context.class));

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
    ConsumeProductOrderQueueHandler handler = new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())));
    SQSEvent.SQSMessage message = message(FIRST);
    SQSEvent event = new SQSEvent();
    event.setRecords(List.of(message));

    for (int count = 1; count <= 3; count++) {
      message.setAttributes(Map.of("ApproximateReceiveCount", Integer.toString(count)));
      assertEquals(List.of(FIRST), handler.handleRequest(event, mock(Context.class))
          .getBatchItemFailures().stream().map(f -> f.getItemIdentifier()).toList());
      verify(queue, never()).failed(any(), any(), any());
    }
    message.setAttributes(Map.of("ApproximateReceiveCount", "4"));
    assertEquals(List.of(FIRST), handler.handleRequest(event, mock(Context.class))
        .getBatchItemFailures().stream().map(f -> f.getItemIdentifier()).toList());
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

    new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper()))).handleRequest(event, mock(Context.class));

    verify(queue).failed(FIRST, "buyer", "ORDER-052");
  }


  @Test
  void batchOfTenSucceedsInFifoOrder() {
    var app = mock(PrepareOrderApplicationServiceV1.class);
    var queue = mock(ProductOrderQueuePort.class);
    when(queue.getStatus(any(), any())).thenAnswer(call -> Optional.of(
        new QueuedProductOrderStatus(call.getArgument(0), "QUEUED", null, null)));
    when(app.prepareLine(any())).thenAnswer(call -> {
      PrepareOrderLineRequest request = call.getArgument(0);
      return PrepareOrderLineResponse.of("order-" + request.getIdempotencyKey(),
          request.getIdempotencyKey(), BigDecimal.TEN, "PAYMENT_PENDING", List.of());
    });
    var ids = java.util.stream.IntStream.range(0, 10)
        .mapToObj(i -> new java.util.UUID(0, i + 1).toString()).toList();
    var event = new SQSEvent();
    event.setRecords(ids.stream().map(ConsumeProductOrderQueueHandlerTest::message).toList());
    var response = new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())))
        .handleRequest(event, mock(Context.class));
    assertTrue(response.getBatchItemFailures().isEmpty());
    var ordered = inOrder(app, queue);
    for (String id : ids) {
      ordered.verify(app).prepareLine(argThat(request -> id.equals(request.getIdempotencyKey())));
      ordered.verify(queue).succeeded(id, "buyer", "order-" + id);
    }
  }

  @Test
  void fourthFailureRetriesOnlyFailedAndUnprocessedMessages() {
    var app = mock(PrepareOrderApplicationServiceV1.class);
    var queue = mock(ProductOrderQueuePort.class);
    when(queue.getStatus(any(), any())).thenAnswer(call -> Optional.of(
        new QueuedProductOrderStatus(call.getArgument(0), "QUEUED", null, null)));
    var ids = java.util.stream.IntStream.range(0, 10)
        .mapToObj(i -> new java.util.UUID(0, i + 1).toString()).toList();
    when(app.prepareLine(any())).thenAnswer(call -> {
      PrepareOrderLineRequest request = call.getArgument(0);
      if (ids.get(3).equals(request.getIdempotencyKey())) throw new IllegalStateException("DB failure");
      return PrepareOrderLineResponse.of("order-" + request.getIdempotencyKey(),
          request.getIdempotencyKey(), BigDecimal.TEN, "PAYMENT_PENDING", List.of());
    });
    var event = new SQSEvent();
    event.setRecords(ids.stream().map(ConsumeProductOrderQueueHandlerTest::message).toList());
    var response = new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())))
        .handleRequest(event, mock(Context.class));
    assertEquals(ids.subList(3, 10), response.getBatchItemFailures().stream()
        .map(f -> f.getItemIdentifier()).toList());
    verify(app, times(4)).prepareLine(any());
    verify(queue, times(3)).succeeded(any(), any(), any());
    verify(queue, never()).failed(any(), any(), any());
  }

  @Test
  void completedRedeliveryDoesNotPrepareAgain() {
    var app = mock(PrepareOrderApplicationServiceV1.class);
    var queue = mock(ProductOrderQueuePort.class);
    when(queue.getStatus(FIRST, "buyer")).thenReturn(Optional.of(
        new QueuedProductOrderStatus(FIRST, "SUCCEEDED", "order-1", null)));
    var event = new SQSEvent();
    event.setRecords(List.of(message(FIRST)));
    assertTrue(new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())))
        .handleRequest(event, mock(Context.class)).getBatchItemFailures().isEmpty());
    verifyNoInteractions(app);
  }

  @Test
  void lowRemainingTimeReturnsWholeBatchWithoutStartingWork() {
    var app = mock(PrepareOrderApplicationServiceV1.class);
    var queue = mock(ProductOrderQueuePort.class);
    var context = mock(Context.class);
    when(context.getRemainingTimeInMillis()).thenReturn(3000);
    var event = new SQSEvent();
    event.setRecords(List.of(message(FIRST), message(SECOND)));
    assertEquals(List.of(FIRST, SECOND), new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())))
        .handleRequest(event, context).getBatchItemFailures().stream()
        .map(f -> f.getItemIdentifier()).toList());
    verifyNoInteractions(app, queue);
  }

  @Test
  void finalBusinessFailureDoesNotBlockNextOrder() {
    var app = mock(PrepareOrderApplicationServiceV1.class);
    var queue = mock(ProductOrderQueuePort.class);
    when(queue.getStatus(any(), any())).thenAnswer(call -> Optional.of(
        new QueuedProductOrderStatus(call.getArgument(0), "QUEUED", null, null)));
    when(app.prepareLine(any())).thenAnswer(call -> {
      PrepareOrderLineRequest request = call.getArgument(0);
      if (FIRST.equals(request.getIdempotencyKey())) throw new TestBusinessException("ORDER-052", 400);
      return PrepareOrderLineResponse.of("order-2", SECOND, BigDecimal.TEN,
          "PAYMENT_PENDING", List.of());
    });
    var event = new SQSEvent();
    event.setRecords(List.of(message(FIRST), message(SECOND)));
    assertTrue(new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())))
        .handleRequest(event, mock(Context.class)).getBatchItemFailures().isEmpty());
    verify(queue).failed(FIRST, "buyer", "ORDER-052");
    verify(queue).succeeded(SECOND, "buyer", "order-2");
  }

  @Test
  void resultWriteFailureRetriesOrderBeforeFollowingMessages() {
    var app = mock(PrepareOrderApplicationServiceV1.class);
    var queue = mock(ProductOrderQueuePort.class);
    when(queue.getStatus(any(), any())).thenAnswer(call -> Optional.of(
        new QueuedProductOrderStatus(call.getArgument(0), "QUEUED", null, null)));
    when(app.prepareLine(any())).thenReturn(PrepareOrderLineResponse.of(
        "order-1", FIRST, BigDecimal.TEN, "PAYMENT_PENDING", List.of()));
    doThrow(new IllegalStateException("receipt write failure"))
        .when(queue).succeeded(FIRST, "buyer", "order-1");
    var event = new SQSEvent();
    event.setRecords(List.of(message(FIRST), message(SECOND)));
    assertEquals(List.of(FIRST, SECOND), new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())))
        .handleRequest(event, mock(Context.class)).getBatchItemFailures().stream()
        .map(f -> f.getItemIdentifier()).toList());
    verify(app, times(1)).prepareLine(any());
  }

  private static final class TestBusinessException extends BusinessException {
    private TestBusinessException(String code, int status) {
      super(code, "테스트 오류", status);
    }
  }

  @Test
  void successReceiptWriteFailureRetriesInsteadOfAcknowledgingBusinessFailure() {
    var app = mock(PrepareOrderApplicationServiceV1.class);
    var queue = mock(ProductOrderQueuePort.class);
    when(queue.getStatus(FIRST, "buyer")).thenReturn(Optional.of(
        new QueuedProductOrderStatus(FIRST, "QUEUED", null, null)));
    when(app.prepareLine(any())).thenReturn(PrepareOrderLineResponse.of("saved-order", FIRST,
        BigDecimal.TEN, "PAYMENT_PENDING", List.of()));
    doThrow(new TestBusinessException("RECEIPT_WRITE", 400)).doNothing()
        .when(queue).succeeded(FIRST, "buyer", "saved-order");
    var handler = new ConsumeProductOrderQueueHandler(
        new com.memecommerce.order.app.prepare.ProductOrderQueueApplicationServiceImplV1(queue, () -> app,
            new com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1(
                com.memecommerce.platform.json.JsonMapperFactory.defaultMapper())));
    var event = new SQSEvent();
    event.setRecords(List.of(message(FIRST)));
    assertEquals(1, handler.handleRequest(event, mock(Context.class)).getBatchItemFailures().size());
    verify(queue, never()).failed(any(), any(), any());
    assertTrue(handler.handleRequest(event, mock(Context.class)).getBatchItemFailures().isEmpty());
    verify(queue, times(2)).succeeded(FIRST, "buyer", "saved-order");
  }

  private static SQSEvent.SQSMessage message(String requestId) {
    SQSEvent.SQSMessage message = new SQSEvent.SQSMessage();
    message.setMessageId(requestId);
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
