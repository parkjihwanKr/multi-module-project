package com.memecommerce.payment.adapters.lambda.burst.confirm;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

class BurstPaymentProcessTest {
  @Test
  void synchronousApprovalUsesPreparedOrderAmountAndAtomicallyStoresPaymentAndOutbox() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    var prepared = fixture.prepare("buyer", 2);
    var response = fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context);
    assertEquals(200, response.getStatusCode(), response.getBody());
    var data = JsonMapperFactory.defaultMapper().readTree(response.getBody()).path("data");
    assertEquals(200, data.path("amount").asLong());
    assertEquals("DONE", data.path("providerStatus").asText());
    fixture.assertStatus("PENDING", "PENDING");
    assertEquals(1, fixture.storage.syncCommits);
    assertTrue(fixture.storage.messages.isEmpty());
    verify(fixture.orders, never()).completeLinePayment(anyString(), anyString());
  }

  @Test
  void asynchronousStreamAndQueueFinishPreparedOrderWithoutApprovingAgain() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    var prepared = fixture.prepare("buyer", 2);
    assertEquals(200, fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context).getStatusCode());
    fixture.publish();
    fixture.assertStatus("PENDING", "PROCESSED");
    assertEquals(1, fixture.storage.messages.size());
    var payload = JsonMapperFactory.defaultMapper().readTree(fixture.storage.messages.get(0).getBody());
    assertEquals(prepared.orderId(), payload.path("orderId").asText());
    assertEquals(prepared.paymentKey(), payload.path("idempotencyKey").asText());
    fixture.consume();
    fixture.assertStatus("SUCCEEDED", "DONE");
    assertEquals("PAID", fixture.orders.getById(prepared.orderId()).getStatus());
    assertEquals(0, fixture.order.reserved);
    assertEquals(2, fixture.order.consumed);
    assertTrue(fixture.order.rows.get("reservations").values().stream()
        .allMatch(row -> "CONSUMED".equals(row.get("status").s())));
    // Stream 및 SQS 재전달에도 후속 처리와 PG 승인을 반복하지 않는다.
    fixture.publish();
    fixture.consume();
    assertEquals(1, fixture.storage.asyncCommits);
    verify(fixture.orders).completeLinePayment(prepared.orderId(), prepared.paymentKey());
    verify(fixture.provider).confirmAndApply(any());
  }

  @Test
  void duplicateSynchronousRequestKeepsOnePaymentAndOneOutbox() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    var prepared = fixture.prepare("buyer", 1);
    for (int i = 0; i < 2; i++)
      assertEquals(200, fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context).getStatusCode());
    assertEquals(1, fixture.approvals.size());
    assertEquals(1, fixture.storage.syncCommits);
    assertEquals(1, fixture.storage.payments().size());
    assertEquals(1, fixture.storage.outboxes().size());
  }

  @Test
  void failedAtomicSaveCanRetrySameApprovalKeyWithoutPartialOutbox() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    var prepared = fixture.prepare("buyer", 1);
    fixture.storage.failNextWrite.set(true);
    assertEquals(500, fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context).getStatusCode());
    assertTrue(fixture.storage.payments().isEmpty());
    assertTrue(fixture.storage.outboxes().isEmpty());
    assertEquals(200, fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context).getStatusCode());
    assertEquals(1, fixture.approvals.size());
    assertEquals(1, fixture.storage.syncCommits);
  }

  @Test
  void providerFailureDoesNotCreateSuccessOutbox() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    var prepared = fixture.prepare("buyer", 1);
    doReturn(new ConfirmProviderResult("TOSS", "failed-key", "receipt", null, "FAILED", null, "KRW", "CARD"))
        .when(fixture.provider).confirmAndApply(any());
    var response = fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context);
    assertEquals(200, response.getStatusCode());
    assertTrue(response.getBody().contains("PG_FAILED"));
    assertTrue(fixture.storage.outboxes().isEmpty());
    verify(fixture.orders).failLinePayment(prepared.orderId(), prepared.paymentKey());
  }

  @Test
  void paymentBeforeOrderPreparationIsRejectedWithoutProviderCall() {
    var fixture = new BurstPaymentProcessFixture();
    var prepared = new BurstPaymentProcessFixture.Prepared("buyer", "not-prepared", UUID.randomUUID().toString());
    assertEquals(404, fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context).getStatusCode());
    verifyNoInteractions(fixture.provider);
    assertTrue(fixture.storage.outboxes().isEmpty());
  }

  @Test
  void streamPublishFailureRemainsRetryableAndEventuallyReachesDone() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    var prepared = fixture.prepare("buyer", 1);
    assertEquals(200, fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context).getStatusCode());
    fixture.storage.failNextPublish.set(true);
    assertThrows(RuntimeException.class, fixture::publish);
    fixture.assertStatus("PENDING", "PENDING");
    fixture.publish();
    fixture.consume();
    fixture.assertStatus("SUCCEEDED", "DONE");
    assertEquals(1, fixture.storage.messages.size());
  }

  @Test
  void consumerFailureReportsFailedAndRemainingMessagesAndCanRetry() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    var first = fixture.prepare("first", 1);
    var second = fixture.prepare("second", 1);
    for (var prepared : List.of(first, second))
      assertEquals(200, fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context).getStatusCode());
    fixture.publish();
    doThrow(new IllegalStateException("일시적인 주문 확정 장애")).doCallRealMethod()
        .when(fixture.orders).completeLinePayment(anyString(), anyString());
    var event = new SQSEvent();
    event.setRecords(new ArrayList<>(fixture.storage.messages));
    var result = fixture.consumer.handleRequest(event, fixture.order.context);
    assertEquals(fixture.storage.messages.stream().map(SQSEvent.SQSMessage::getMessageId).toList(),
        result.getBatchItemFailures().stream().map(f -> f.getItemIdentifier()).toList());
    fixture.assertStatus("PENDING", "PROCESSED");
    fixture.consume();
    fixture.assertStatus("SUCCEEDED", "DONE");
    assertEquals(2, fixture.storage.asyncCommits);
    verify(fixture.provider, times(2)).confirmAndApply(any());
  }

  @Test
  void paymentFinalizeFailureAfterOrderIsPaidDoesNotConsumeReservationTwiceOnRetry() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    var prepared = fixture.prepare("buyer", 2);
    assertEquals(200, fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context).getStatusCode());
    fixture.publish();
    fixture.storage.failNextWrite.set(true);
    var event = new SQSEvent();
    event.setRecords(new ArrayList<>(fixture.storage.messages));
    assertEquals(1, fixture.consumer.handleRequest(event, fixture.order.context).getBatchItemFailures().size());
    assertEquals("PAID", fixture.orders.getById(prepared.orderId()).getStatus());
    assertEquals(2, fixture.order.consumed);
    fixture.assertStatus("PENDING", "PROCESSED");
    fixture.consume();
    fixture.assertStatus("SUCCEEDED", "DONE");
    assertEquals(2, fixture.order.consumed);
    assertEquals(0, fixture.order.reserved);
    assertEquals(1, fixture.storage.asyncCommits);
    verify(fixture.provider).confirmAndApply(any());
  }

  @Test
  void differentConfirmationKeyCannotApproveAnAlreadyClaimedOrder() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    var prepared = fixture.prepare("buyer", 1);
    assertEquals(200, fixture.handler.handleRequest(fixture.event(prepared), fixture.order.context).getStatusCode());
    var conflicting = new BurstPaymentProcessFixture.Prepared(prepared.sub(), prepared.orderId(), UUID.randomUUID().toString());
    assertEquals(409, fixture.handler.handleRequest(fixture.event(conflicting), fixture.order.context).getStatusCode());
    verify(fixture.provider).confirmAndApply(any());
    assertEquals(1, fixture.storage.syncCommits);
  }

  @Test
  void fiftySynchronousApprovalsCompleteWithinFiveSecondsAndAllContinueAsynchronously() throws Exception {
    var fixture = new BurstPaymentProcessFixture();
    List<BurstPaymentProcessFixture.Prepared> prepared = new ArrayList<>();
    for (int i = 0; i < 50; i++) prepared.add(fixture.prepare("buyer-" + i, 2));
    assertEquals(50, fixture.order.committedOrders);
    assertEquals(100, fixture.order.reserved);
    fixture.providerDelayMs = 200; // 실제 PG 지연을 측정한 값이 아닌 인위적인 대기 조건이다.
    var executor = Executors.newFixedThreadPool(50);
    var ready = new CountDownLatch(50);
    var start = new CountDownLatch(1);
    List<Future<Long>> results = new ArrayList<>();
    long elapsed;
    List<Long> latencies = new ArrayList<>();
    try {
      for (var order : prepared) results.add(executor.submit(() -> {
        ready.countDown();
        assertTrue(start.await(10, TimeUnit.SECONDS));
        long began = System.nanoTime();
        var response = fixture.handler.handleRequest(fixture.event(order), fixture.order.context);
        assertEquals(200, response.getStatusCode(), response.getBody());
        assertTrue(response.getBody().contains("DONE"));
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - began);
      }));
      assertTrue(ready.await(10, TimeUnit.SECONDS));
      long began = System.nanoTime();
      long deadline = began + TimeUnit.SECONDS.toNanos(5);
      start.countDown();
      for (var result : results) {
        long remaining = deadline - System.nanoTime();
        assertTrue(remaining > 0, "50건 승인 완료 시간 초과");
        latencies.add(result.get(remaining, TimeUnit.NANOSECONDS));
      }
      elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - began);
      assertTrue(elapsed <= 5000, "50건 승인 완료는 5초 이하여야 한다: " + elapsed);
      fixture.assertStatus("PENDING", "PENDING");
      assertEquals(50, fixture.approvals.size());
      assertEquals(50, fixture.storage.syncCommits);
      assertEquals(50, fixture.storage.payments().size());
      assertEquals(50, fixture.storage.outboxes().size());
    } finally {
      start.countDown();
      executor.shutdownNow();
      assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
    }
    fixture.publish();
    fixture.consume();
    fixture.assertStatus("SUCCEEDED", "DONE");
    assertEquals(50, fixture.storage.asyncCommits);
    assertEquals(0, fixture.order.reserved);
    assertEquals(100, fixture.order.consumed);
    assertTrue(prepared.stream().allMatch(item -> "PAID".equals(fixture.orders.getById(item.orderId()).getStatus())));
    assertTrue(fixture.order.rows.get("reservations").values().stream()
        .allMatch(row -> "CONSUMED".equals(row.get("status").s())));
    verify(fixture.orders, times(50)).completeLinePayment(anyString(), anyString());
    verify(fixture.provider, times(50)).confirmAndApply(any());
    // 전체 경로 재전달 후에도 주문 예약과 결제 후속 처리가 증가하지 않는다.
    fixture.order.drain();
    fixture.publish();
    fixture.consume();
    assertEquals(50, fixture.order.rows.get("reservations").size());
    assertEquals(50, fixture.storage.asyncCommits);
    Collections.sort(latencies);
    long p95 = latencies.get(47);
    var output = Path.of("build/reports/burst-process/local-payment-capacity.json");
    Files.createDirectories(output.getParent());
    Files.writeString(output, "{\"environment\":\"LOCAL_ONLY\",\"requests\":50,\"concurrency\":50,"
        + "\"syntheticProviderDelayMs\":200,\"elapsedMs\":" + elapsed + ",\"p95Ms\":" + p95
        + ",\"paymentsStored\":50,\"outboxesStored\":50,\"asyncCompleted\":50,\"deadlineMs\":5000}");
    System.out.printf("LOCAL_ONLY payment approvals=50 elapsedMs=%d p95Ms=%d asyncCompleted=50%n", elapsed, p95);
  }
}
