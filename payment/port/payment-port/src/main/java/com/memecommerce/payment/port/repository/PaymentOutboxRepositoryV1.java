package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import com.memecommerce.payment.port.usecase.result.PaymentOutboxResult;
import java.time.Instant;
import java.util.Optional;

public interface PaymentOutboxRepositoryV1 {
  Optional<PaymentOutboxResult> getOrEmpty(String id);
  boolean markProcessingIfPending(PaymentOutboxQuery query, Instant now);
  boolean markProcessedIfProcessing(PaymentOutboxQuery query, Instant now);
  boolean markProcessingIfProcessed(PaymentOutboxQuery query, Instant now);
  boolean markDoneIfProcessing(PaymentOutboxQuery query, Instant now);
  boolean markFailedIfProcessing(PaymentOutboxQuery query, Instant now);
  boolean markFailedIfPending(PaymentOutboxQuery query, Instant now);
  boolean markPendingIfProcessing(PaymentOutboxQuery query, Instant now);
  boolean updateStatusIfExpected(
      PaymentOutboxQuery query,
      PaymentOutboxStatusPort expected,
      PaymentOutboxStatusPort toStatus,
      Instant now);
}