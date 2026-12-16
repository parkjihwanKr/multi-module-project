package com.memecommerce.order.adapters.lambda.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.port.export.snapshot.ProductSalesSnapshot;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 실제 Handler/app/queue adapter/txn repository를 연결하고 AWS SDK 경계만 대체한다. */
class BurstProductOrderProcessTest {
  @ParameterizedTest(name = "50 API arrivals over {0} seconds")
  @ValueSource(ints = {5, 1})
  void fiftyDistinctBuyersAreAcceptedAndPreparedWithoutDuplicateReservations(int seconds) throws Exception {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(100);
    ScheduledExecutorService sender = Executors.newScheduledThreadPool(16);
    List<ScheduledFuture<Integer>> pending = new ArrayList<>();
    long started = System.nanoTime();
    try {
      for (int index = 0; index < 50; index++) {
        String sub = "buyer-" + index;
        String key = UUID.randomUUID().toString();
        pending.add(sender.schedule(() -> fixture.handler.handleRequest(event(sub, key, 2), fixture.context)
            .getStatusCode(), (long) index * seconds * 1000 / 50, TimeUnit.MILLISECONDS));
      }
      for (Future<Integer> result : pending) assertEquals(202, result.get(15, TimeUnit.SECONDS));
    } finally {
      sender.shutdownNow();
    }
    long intakeMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
    assertEquals(50, fixture.messages.size());
    verify(fixture.products, times(50)).getBurstSalesSnapshot("product-a");
    verifyNoInteractions(fixture.users);
    fixture.drain();
    assertEquals(50, fixture.committedOrders);
    assertEquals(100, fixture.reserved);
    assertEquals(0, fixture.available);
    assertEquals(50, fixture.rows.get("reservations").size());
    assertEquals(50, fixture.rows.get("outbox").size());
    assertEquals(50, fixture.counts.size());
    assertTrue(fixture.counts.values().stream().allMatch(count -> count == 1));
    assertTrue(fixture.rows.get("receipts").values().stream()
        .allMatch(row -> "SUCCEEDED".equals(row.get("status").s())));
    // 완료 메시지 재전달에도 예약과 사용자 주문 횟수가 증가하지 않는다.
    fixture.drain();
    assertEquals(50, fixture.committedOrders);
    assertEquals(100, fixture.reserved);
    System.out.printf("LOCAL_ONLY duration=%ds accepted=50 prepared=50 intakeMs=%d%n", seconds, intakeMs);
  }

  @Test
  void concurrentDifferentKeysForSameBuyerCannotExceedOneOrder() throws Exception {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(100);
    ExecutorService callers = Executors.newFixedThreadPool(20);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<Boolean>> results = new ArrayList<>();
    try {
      for (int i = 0; i < 20; i++) results.add(callers.submit(() -> {
        var dto = JsonMapperFactory.defaultMapper().readValue(
            event("buyer", UUID.randomUUID().toString(), 2).getBody(),
            com.memecommerce.order.api.dto.OrderRequestDto.BurstPrepareProductDto.class);
        var request = com.memecommerce.order.api.converter.OrderApiConverter.toPrepareLineRequest(
            com.memecommerce.order.api.converter.OrderApiConverter.toBurstPrepareLineDto(dto),
            "buyer", UUID.randomUUID().toString());
        start.await();
        try {
          fixture.service.prepare(request);
          return true;
        } catch (com.memecommerce.order.domain.exception.OrderCustomException failure) {
          assertEquals(com.memecommerce.order.domain.exception.OrderExceptionCode.BURST_ORDER_LIMIT_EXCEEDED,
              failure.getCode());
          return false;
        }
      }));
      start.countDown();
      int succeeded = 0;
      for (Future<Boolean> result : results) if (result.get(10, TimeUnit.SECONDS)) succeeded++;
      assertEquals(1, succeeded);
      assertEquals(2, fixture.reserved);
      assertEquals(1, fixture.committedOrders);
    } finally {
      callers.shutdownNow();
    }
  }

  @Test
  void sameBuyerDifferentKeysOnlyCommitsOneOrderAndSameKeyCanRetry() throws Exception {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(10);
    String first = UUID.randomUUID().toString();
    String second = UUID.randomUUID().toString();
    assertEquals(202, fixture.handler.handleRequest(event("buyer", first, 2), fixture.context).getStatusCode());
    assertEquals(202, fixture.handler.handleRequest(event("buyer", second, 2), fixture.context).getStatusCode());
    fixture.drain();
    assertEquals(1, fixture.committedOrders);
    assertEquals(2, fixture.reserved);
    assertEquals("SUCCEEDED", fixture.queue.getStatus(first, "buyer").orElseThrow().status());
    assertEquals("ORDER-054", fixture.queue.getStatus(second, "buyer").orElseThrow().errorCode());
    assertEquals(202, fixture.handler.handleRequest(event("buyer", first, 2), fixture.context).getStatusCode());
    assertEquals(2, fixture.messages.size());
    fixture.drain();
    assertEquals(1, fixture.committedOrders);
  }

  @Test
  void rejectedStockDoesNotConsumeBuyerLimit() throws Exception {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(1);
    String key = UUID.randomUUID().toString();
    fixture.handler.handleRequest(event("buyer", key, 2), fixture.context);
    fixture.drain();
    assertEquals("ORDER-052", fixture.queue.getStatus(key, "buyer").orElseThrow().errorCode());
    assertTrue(fixture.counts.isEmpty());
    assertEquals(0, fixture.committedOrders);
    fixture.available = 2;
    fixture.messages.clear();
    fixture.handler.handleRequest(event("buyer", UUID.randomUUID().toString(), 2), fixture.context);
    fixture.drain();
    assertEquals(1, fixture.committedOrders);
  }

  @Test
  void quantityThreeAndDigitalTypeAreRejectedBeforeQueuePublication() {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(10);
    assertEquals(400, fixture.handler.handleRequest(event("buyer", UUID.randomUUID().toString(), 3), fixture.context).getStatusCode());
    var digital = event("buyer", UUID.randomUUID().toString(), 1);
    digital.setBody(digital.getBody().replace("\"quantity\":1", "\"quantity\":1,\"targetType\":\"EMOJI\""));
    assertEquals(400, fixture.handler.handleRequest(digital, fixture.context).getStatusCode());
    assertEquals(0, fixture.messages.size());
  }

  @Test
  void changedPriceAndExpiredSaleDoNotReserveStock() throws Exception {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(10);
    var priceChanged = event("buyer-a", UUID.randomUUID().toString(), 1);
    priceChanged.setBody(priceChanged.getBody().replace("\"unitPrice\":\"100\"", "\"unitPrice\":\"99\""));
    fixture.handler.handleRequest(priceChanged, fixture.context);
    fixture.drain();
    assertEquals(0, fixture.committedOrders);
    fixture.messages.clear();
    when(fixture.products.getOnSalesSnapshot(any())).thenReturn(ProductSalesSnapshot.of("product-a", "seller", "상품", "상품 설명",
        new BigDecimal("100"), "ON_SALE", BurstProductOrderFixture.NOW.minusSeconds(60), BurstProductOrderFixture.NOW));
    fixture.handler.handleRequest(event("buyer-b", UUID.randomUUID().toString(), 1), fixture.context);
    fixture.drain();
    assertEquals(0, fixture.reserved);
    assertTrue(fixture.counts.isEmpty());
  }

  @Test
  void fifoStopsAfterInfrastructureFailureAndReturnsRemainingMessages() throws Exception {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(10);
    fixture.handler.handleRequest(event("buyer-a", UUID.randomUUID().toString(), 1), fixture.context);
    fixture.handler.handleRequest(event("buyer-b", UUID.randomUUID().toString(), 1), fixture.context);
    when(fixture.products.getOnSalesSnapshot(any())).thenThrow(new IllegalStateException("temporary failure"));
    var result = fixture.consumer.handleRequest(fixture.batch(fixture.messages), fixture.context);
    assertEquals(2, result.getBatchItemFailures().size());
    assertEquals(0, fixture.committedOrders);
  }

  @Test
  void completionWriteFailureRetriesWithoutDuplicatingCommittedOrder() {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(10);
    String key = UUID.randomUUID().toString();
    fixture.handler.handleRequest(event("buyer", key, 2), fixture.context);
    doThrow(com.memecommerce.order.domain.exception.OrderCustomException.invalidArgument("기록 실패"))
        .doCallRealMethod().when(fixture.queue).succeeded(eq(key), eq("buyer"), anyString());
    var first = fixture.consumer.handleRequest(fixture.batch(fixture.messages), fixture.context);
    assertEquals(1, first.getBatchItemFailures().size());
    assertEquals(1, fixture.committedOrders);
    assertEquals("QUEUED", fixture.queue.getStatus(key, "buyer").orElseThrow().status());
    var retried = fixture.consumer.handleRequest(fixture.batch(fixture.messages), fixture.context);
    assertTrue(retried.getBatchItemFailures().isEmpty());
    assertEquals("SUCCEEDED", fixture.queue.getStatus(key, "buyer").orElseThrow().status());
    assertEquals(1, fixture.committedOrders);
    assertEquals(2, fixture.reserved);
  }

  @Test
  void failureWriteFailureReturnsMessageForRetry() {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(0);
    String key = UUID.randomUUID().toString();
    fixture.handler.handleRequest(event("buyer", key, 1), fixture.context);
    doThrow(new IllegalStateException("status unavailable"))
        .doCallRealMethod().when(fixture.queue).failed(eq(key), eq("buyer"), anyString());
    assertEquals(1, fixture.consumer.handleRequest(fixture.batch(fixture.messages), fixture.context)
        .getBatchItemFailures().size());
    assertTrue(fixture.consumer.handleRequest(fixture.batch(fixture.messages), fixture.context)
        .getBatchItemFailures().isEmpty());
    assertEquals("ORDER-052", fixture.queue.getStatus(key, "buyer").orElseThrow().errorCode());
    assertEquals(0, fixture.committedOrders);
  }

  @Test
  void exhaustedTransientFailureRecordsFailureAndReturnsMessageForDlq() {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(10);
    String key = UUID.randomUUID().toString();
    fixture.handler.handleRequest(event("buyer", key, 1), fixture.context);
    fixture.messages.get(0).setAttributes(Map.of("ApproximateReceiveCount", "4"));
    when(fixture.products.getOnSalesSnapshot(any())).thenThrow(new IllegalStateException("temporary failure"));
    assertEquals(1, fixture.consumer.handleRequest(fixture.batch(fixture.messages), fixture.context)
        .getBatchItemFailures().size());
    assertEquals("FAILED", fixture.queue.getStatus(key, "buyer").orElseThrow().status());
    assertEquals(0, fixture.committedOrders);
  }

  @Test
  void insufficientLambdaTimeReturnsAllMessagesWithoutProcessing() {
    BurstProductOrderFixture fixture = new BurstProductOrderFixture(10);
    fixture.handler.handleRequest(event("buyer-a", UUID.randomUUID().toString(), 1), fixture.context);
    fixture.handler.handleRequest(event("buyer-b", UUID.randomUUID().toString(), 1), fixture.context);
    clearInvocations(fixture.products);
    when(fixture.context.getRemainingTimeInMillis()).thenReturn(1000);
    assertEquals(2, fixture.consumer.handleRequest(fixture.batch(fixture.messages), fixture.context)
        .getBatchItemFailures().size());
    verifyNoInteractions(fixture.products);
    assertEquals(0, fixture.committedOrders);
  }

  static APIGatewayV2HTTPEvent event(String sub, String key, int quantity) {
    return BurstProductOrderFixture.event(sub, key, quantity);
  }

}
