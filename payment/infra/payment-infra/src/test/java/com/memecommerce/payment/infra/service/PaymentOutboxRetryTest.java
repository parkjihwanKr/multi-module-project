package com.memecommerce.payment.infra.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import com.memecommerce.common.contract.retry.*;
import com.memecommerce.payment.infra.repository.PaymentOutboxDdbAdapterV1;
import com.memecommerce.payment.port.usecase.result.PaymentOutboxResult;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PaymentOutboxRetryTest {
  private final Instant now = Instant.parse("2026-10-12T00:00:00Z");
  private final PaymentOutboxDdbAdapterV1 outbox = mock(PaymentOutboxDdbAdapterV1.class);
  private final RetryTaskDdbAdapter retries = mock(RetryTaskDdbAdapter.class);
  private final SqsEventPublisher publisher = mock(SqsEventPublisher.class);
  private final PaymentOutboxProcessorServiceImplV1 service = new PaymentOutboxProcessorServiceImplV1(
      Clock.fixed(now, ZoneOffset.UTC), outbox, publisher, "queue", retries);

  @Test void consumerCanClaimMessageBeforePublisherRecordsProcessed() {
    given(PaymentOutboxStatusPort.PENDING);
    assertTrue(service.claimForConsume("event"));
    verify(outbox).claimWithLease(any(), any(), any());
  }

  @Test void processingLeaseContentionIsRetriedInsteadOfAcknowledged() {
    given(PaymentOutboxStatusPort.PROCESSING);
    when(retries.claim("PAYMENT_CONSUME#event")).thenThrow(new RetryDeferredException(now.plusSeconds(120)));
    assertThrows(RetryDeferredException.class, () -> service.claimForConsume("event"));
    verify(outbox, never()).claimWithLease(any(), any(), any());
  }

  @Test void alreadyCommittedOutboxRepairsRetryMetadataAndDoesNotRepeatEffects() {
    given(PaymentOutboxStatusPort.DONE);
    when(retries.get("PAYMENT_CONSUME#event")).thenReturn(Optional.of(task()));
    assertFalse(service.claimForConsume("event"));
    verify(retries).completeCommitted("PAYMENT_CONSUME#event");
    verify(retries, never()).claim(any());
  }

  @Test void failureRequeuesWithOwnerTokenAndPersistedJitter() {
    given(PaymentOutboxStatusPort.PROCESSED);
    assertTrue(service.claimForConsume("event"));
    when(retries.failed(any(), any(), any(), eq(true))).thenReturn(now.plusSeconds(12));
    assertEquals(now.plusSeconds(12), assertThrows(RetryDeferredException.class,
        () -> service.requeue("event", "STORAGE_FAILED")).getNextRetryAt());
    verify(outbox).finishWithLease("event", "owner", "PROCESSED", now);
    verify(retries).failed(any(), eq("STORAGE_FAILED"), any(), eq(true));
  }

  private void given(PaymentOutboxStatusPort status) {
    when(outbox.getOrEmpty("event")).thenReturn(Optional.of(PaymentOutboxResult.of("event", "PAYMENT_CONFIRMED", status,
        "payment", "ORDER", "order", "order", "buyer", "key", 1L, now, now)));
    when(retries.createIfAbsent(any())).thenAnswer(call -> call.getArgument(0));
    when(retries.claim("PAYMENT_CONSUME#event")).thenReturn(task());
  }
  private RetryTask task() {
    return RetryTask.of("PAYMENT_CONSUME#event", "PAYMENT_CONSUME", "event",
        RetryState.of("PROCESSING", 2, now, now, "", "", now.plusSeconds(120), "owner", now.plusSeconds(86400)));
  }
}
