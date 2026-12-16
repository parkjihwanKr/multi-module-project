package com.memecommerce.order.adapters.lambda.burst.prepare;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.exception.RetryClassifiedFailure;
import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.CommerceCatalogSnapshot;
import com.memecommerce.common.contract.retry.RetryState;
import com.memecommerce.common.contract.retry.RetryTask;
import com.memecommerce.order.app.burst.prepare.CostOptimizedBurstPrepareEmojiItemOrderApplicationServiceImplV1;
import com.memecommerce.order.app.burst.prepare.policy.BurstPrepareEmojiItemOrderPolicy;
import com.memecommerce.order.contract.queue.EmojiItemOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrder;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrderStatus;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderLine;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.prepare.queue.EmojiItemOrderMessageServiceImplV1;
import com.memecommerce.order.port.burst.prepare.BurstPrepareEmojiItemOrderServiceV1;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
/** 실제 메시지 직렬화·소비·Catalog 주문 정책을 연결한다. 외부 저장소만 대체한다. */
class CostOptimizedBurstEmojiItemOrderProcessTest {
  final EmojiItemOrderQueuePort queue = mock(EmojiItemOrderQueuePort.class);
  final BurstPrepareEmojiItemOrderServiceV1 orders = mock(BurstPrepareEmojiItemOrderServiceV1.class);
  final UserQueryOutboundPortV1 users = mock(UserQueryOutboundPortV1.class);
  final CommerceCatalogQueryOutboundPortV1 catalog = mock(CommerceCatalogQueryOutboundPortV1.class);
  final Map<String, Order> savedOrders = new HashMap<>();
  final Map<String, QueuedEmojiItemOrderStatus> receipts = new HashMap<>();
  final List<SQSEvent.SQSMessage> sent = new ArrayList<>();
  final CostOptimizedBurstPrepareEmojiItemOrderApplicationServiceImplV1 app;
  final ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler consumer;

  CostOptimizedBurstEmojiItemOrderProcessTest() {
    var policy = new BurstPrepareEmojiItemOrderPolicy();
    app = new CostOptimizedBurstPrepareEmojiItemOrderApplicationServiceImplV1(queue, orders, catalog,
        new EmojiItemOrderMessageServiceImplV1(JsonMapperFactory.defaultMapper()), policy, 6);
    consumer = new ConsumeCostOptimizedBurstEmojiItemOrderQueueHandler(app);
    when(catalog.getSnapshotByTarget(any())).thenAnswer(invocation -> {
      var query = (GetCommerceCatalogQuery)
          invocation.getArgument(0);
      return CommerceCatalogSnapshot.builder().targetId(query.getTargetId()).targetType(query.getTargetType())
          .price(new BigDecimal("100")).ownerSub("seller").status("ON_SALE").build();
    });
    when(orders.get(any())).thenAnswer(i -> Optional.ofNullable(savedOrders.get(i.getArgument(0))));
    when(orders.prepare(any())).thenAnswer(i -> {
      var order = prepared(i.getArgument(0));
      savedOrders.put(order.getId(), order);
      return order;
    });
    when(queue.enqueue(any())).thenAnswer(i -> {
      QueuedEmojiItemOrder order = i.getArgument(0);
      receipts.put(order.requestId(), new QueuedEmojiItemOrderStatus(order.requestId(), "QUEUED", null, null));
      var message = new SQSEvent.SQSMessage();
      message.setMessageId(order.requestId());
      message.setBody(JsonMapperFactory.defaultMapper().writeValueAsString(order));
      message.setAttributes(Map.of("ApproximateReceiveCount", "1"));
      sent.add(message);
      return receipts.get(order.requestId());
    });
    when(queue.getStatus(any(), any())).thenAnswer(i -> Optional.ofNullable(receipts.get(i.getArgument(0))));
    doAnswer(i -> {
      String id = i.getArgument(0);
      receipts.put(id, new QueuedEmojiItemOrderStatus(id, "SUCCEEDED", i.getArgument(2), null));
      return null;
    }).when(queue).succeeded(any(), any(), any());
    doAnswer(i -> {
      String id = i.getArgument(0);
      receipts.put(id, new QueuedEmojiItemOrderStatus(id, "FAILED", null, i.getArgument(2)));
      return null;
    }).when(queue).failed(any(), any(), any());
  }

  @ParameterizedTest
  @ValueSource(strings = {"EMOJI", "MEME_EMOJI"})
  void burstOrdersUseDigitalPolicyAndRedeliveryDoesNotCreateDuplicateOrders(String type) {
    for (int index = 0; index < 50; index++) app.enqueue(request(type, "100"));
    assertEquals(0, savedOrders.size(), "enqueue는 주문 생성 없이 접수만 한다.");
    assertTrue(consumer.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    assertEquals(50, savedOrders.size());
    assertTrue(receipts.values().stream().allMatch(s -> "SUCCEEDED".equals(s.status())));
    assertTrue(savedOrders.values().stream().flatMap(o -> o.getLines().stream())
        .allMatch(line -> type.equals(line.getTargetType().getCode()) && line.getReservationId() == null));
    assertTrue(consumer.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    verify(orders, times(50)).prepare(any());
    verifyNoInteractions(users);
  }

  @Test
  void catalogPriceFailureIsRecordedAndNextOrderContinues() {
    app.enqueue(request("EMOJI", "999"));
    app.enqueue(request("MEME_EMOJI", "100"));
    assertTrue(consumer.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    assertEquals("FAILED", receipts.get(sent.get(0).getMessageId()).status());
    assertEquals("SUCCEEDED", receipts.get(sent.get(1).getMessageId()).status());
    assertEquals(1, savedOrders.size());
  }

  @Test
  void failedResultWriteReusesCommittedOrderOnRedelivery() {
    app.enqueue(request("MEME_EMOJI", "100"));
    var first = new AtomicBoolean(true);
    doAnswer(i -> {
      if (first.getAndSet(false)) throw new IllegalStateException("result response lost");
      String id = i.getArgument(0);
      receipts.put(id, new QueuedEmojiItemOrderStatus(id, "SUCCEEDED", i.getArgument(2), null));
      return null;
    }).when(queue).succeeded(any(), any(), any());
    assertEquals(1, consumer.handleRequest(event(sent), null).getBatchItemFailures().size());
    assertTrue(consumer.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    assertEquals("SUCCEEDED", receipts.get(sent.get(0).getMessageId()).status());
    verify(orders, times(1)).prepare(any());
  }

  @Test
  void infrastructureFailureReturnsFailedAndUnprocessedFifoMessages() {
    app.enqueue(request("EMOJI", "100"));
    app.enqueue(request("MEME_EMOJI", "100"));
    doThrow(new IllegalStateException("DynamoDB unavailable")).when(orders).prepare(any());
    assertEquals(2, consumer.handleRequest(event(sent), null).getBatchItemFailures().size());
    assertTrue(receipts.values().stream().allMatch(s -> "QUEUED".equals(s.status())));
    verify(orders, times(1)).prepare(any());
    sent.get(0).setAttributes(Map.of("ApproximateReceiveCount", "6"));
    assertTrue(consumer.handleRequest(event(List.of(sent.get(0))), null).getBatchItemFailures().isEmpty());
    assertEquals("FAILED", receipts.get(sent.get(0).getMessageId()).status());
  }

  @Test
  void exhaustedRetryRecognizesAnAlreadyCommittedDigitalOrder() {
    app.enqueue(request("MEME_EMOJI", "100"));
    assertTrue(consumer.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    String id = sent.get(0).getMessageId();
    receipts.put(id, new QueuedEmojiItemOrderStatus(id, "FAILED", null, "RETRY_EXHAUSTED"));
    var now = Instant.parse("2026-10-30T00:00:00Z");
    var task = RetryTask.of("prepare", "ORDER_PREPARE", "{}",
        RetryState.of("FAILED", 6, now, now,
            "RETRY_EXHAUSTED", "", now, "lease", now.plusSeconds(3600)));
    when(queue.claimProcessing(any())).thenReturn(task);
    assertTrue(consumer.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    assertEquals("SUCCEEDED", receipts.get(id).status());
    verify(orders, times(1)).prepare(any());
    verify(queue).confirmProcessingCompleted(any());
  }

  @Test
  void mismatchedMessageTypeCannotCreateOrder() throws Exception {
    app.enqueue(request("EMOJI", "100"));
    var message = sent.get(0);
    var parsed = JsonMapperFactory.defaultMapper().readValue(message.getBody(), QueuedEmojiItemOrder.class);
    message.setBody(JsonMapperFactory.defaultMapper().writeValueAsString(new QueuedEmojiItemOrder(
        parsed.requestId(), parsed.orderedSub(), parsed.emojiItemId(), "MEME_EMOJI", parsed.requestBody())));
    assertEquals(1, consumer.handleRequest(event(sent), null).getBatchItemFailures().size());
    verify(orders, never()).prepare(any());
  }

  @Test
  void rejectsProductAndRecoversPendingPublishes() {
    assertThrows(RuntimeException.class, () -> app.enqueue(request("PRODUCT", "100")));
    app.recoverPendingPublishes();
    verify(queue).recoverPendingPublishes();
  }

  @Test
  void dlqReconcilesCommitWithoutReapplyingCatalogPolicy() {
    app.enqueue(request("EMOJI", "100"));
    assertTrue(consumer.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    String id = sent.get(0).getMessageId();
    receipts.put(id, new QueuedEmojiItemOrderStatus(id, "QUEUED", null, null));
    clearInvocations(catalog, queue);
    var dlq = new ReconcileCostOptimizedBurstEmojiItemOrderDlqHandler(app);
    assertTrue(dlq.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    assertEquals("SUCCEEDED", receipts.get(id).status());
    verifyNoInteractions(catalog);
    verify(orders, times(1)).prepare(any());
    verify(queue, never()).claimProcessing(any());
  }

  @Test
  void dlqMarksUncommittedRequestFailedButRetainsItOnDatabaseFailure() {
    app.enqueue(request("EMOJI", "100"));
    var dlq = new ReconcileCostOptimizedBurstEmojiItemOrderDlqHandler(app);
    when(orders.get(any())).thenThrow(new IllegalStateException("database unavailable"));
    assertEquals(1, dlq.handleRequest(event(sent), null).getBatchItemFailures().size());
    assertEquals("QUEUED", receipts.get(sent.get(0).getMessageId()).status());
    doReturn(Optional.empty()).when(orders).get(any());
    assertTrue(dlq.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    assertEquals("FAILED", receipts.get(sent.get(0).getMessageId()).status());
    verify(orders, never()).prepare(any());
  }

  @Test
  void dlqNotifiesWithMetadataAndRetainsOnlyReconciliationFailures() throws Exception {
    app.enqueue(request("EMOJI", "100"));
    String messageId = sent.get(0).getMessageId();
    var outcomes = new ArrayList<Boolean>();
    var handler = new ReconcileCostOptimizedBurstEmojiItemOrderDlqHandler(app, (id, reconciled) -> {
      assertEquals(messageId, id);
      outcomes.add(reconciled);
      throw new IllegalStateException("SNS unavailable");
    });

    when(orders.get(any())).thenThrow(new IllegalStateException("database unavailable"));
    assertEquals(1, handler.handleRequest(event(sent), null).getBatchItemFailures().size());
    doReturn(Optional.empty()).when(orders).get(any());
    assertTrue(handler.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    assertEquals(List.of(false, true), outcomes);

    var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
    var message = mapper.readTree(DlqSlackNotifier.notification(mapper, messageId, false));
    assertEquals("custom", message.get("source").asText());
    assertEquals(messageId, message.get("id").asText());
    assertTrue(message.path("content").path("description").asText().contains("retained"));
    assertFalse(message.toString().contains("requestBody"));
  }

  private static final class ClassifiedCatalogFailure extends BusinessException implements RetryClassifiedFailure {
    private final boolean retryable;
    ClassifiedCatalogFailure(boolean retryable) {
      super("CATALOG_FAILURE", "catalog lookup failed", 500);
      this.retryable = retryable;
    }
    @Override public boolean isRetryable() { return retryable; }
  }

  @Test
  void permanentCatalogFailureBecomesTerminalWithoutRedelivery() {
    app.enqueue(request("EMOJI", "100"));
    doThrow(new ClassifiedCatalogFailure(false)).when(catalog).getSnapshotByTarget(any());
    assertTrue(consumer.handleRequest(event(sent), null).getBatchItemFailures().isEmpty());
    assertEquals("FAILED", receipts.get(sent.get(0).getMessageId()).status());
    verify(orders, never()).prepare(any());
    verify(catalog, times(1)).getSnapshotByTarget(any());
  }

  @Test
  void transientCatalogFailureStaysQueuedForRedelivery() {
    app.enqueue(request("EMOJI", "100"));
    doThrow(new ClassifiedCatalogFailure(true)).when(catalog).getSnapshotByTarget(any());
    assertEquals(1, consumer.handleRequest(event(sent), null).getBatchItemFailures().size());
    assertEquals("QUEUED", receipts.get(sent.get(0).getMessageId()).status());
    verify(orders, never()).prepare(any());
  }

  static Order prepared(PrepareOrderLinesCommand command) {
    return new OrderFactory().prepared(Order.builder().id(command.id()).totalPrice(command.totalPrice())
        .quantity(command.quantity()).orderedSub(command.orderedSub()).idempotencyKey(command.idempotencyKey())
        .recipientName(command.recipientName()).recipientPhoneNumber(command.recipientPhoneNumber())
        .recipientAddress(command.recipientAddress()).shippingMemo(command.shippingMemo())
        .lines(command.lines().stream().map(line -> OrderLine.builder().targetType(line.targetType())
            .targetId(line.targetId()).quantity(line.quantity()).unitPrice(line.unitPrice())
            .totalPrice(line.totalPrice()).reservationId(line.reservationId()).build()).toList()).build(),
        Instant.parse("2026-10-30T00:00:00Z"));
  }

  PrepareOrderLineRequest request(String type, String price) {
    String body = "{\"items\":[{\"targetId\":\"item-a\",\"targetType\":\"" + type
        + "\",\"quantity\":1,\"unitPrice\":\"" + price + "\"}],\"useProfileShippingInfo\":false}";
    return PrepareOrderLineRequest.of("buyer", UUID.randomUUID().toString(),
        List.of(PrepareOrderLineRequest.Item.of("item-a", type, 1, new BigDecimal(price), null)),
        false, "recipient", "01012345678", "Seoul", null, body);
  }

  static SQSEvent event(List<SQSEvent.SQSMessage> messages) {
    var event = new SQSEvent();
    event.setRecords(messages);
    return event;
  }
}
