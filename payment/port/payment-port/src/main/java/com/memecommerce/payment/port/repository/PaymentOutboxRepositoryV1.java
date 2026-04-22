package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import java.util.Optional;

public interface PaymentOutboxRepositoryV1 {
  Optional<PaymentOutboxQuery> getOrEmpty(String id);

  boolean markProcessingIfPending(PaymentOutboxQuery query);

  boolean markDoneIfProcessing(PaymentOutboxQuery query);

  boolean markFailedIfProcessing(PaymentOutboxQuery query);

  boolean markFailedIfPending(PaymentOutboxQuery query);

  boolean markPendingIfProcessing(PaymentOutboxQuery query);

  boolean updateStatusIfExpected(
      PaymentOutboxQuery query,
      PaymentOutboxStatusPort expected,
      PaymentOutboxStatusPort toStatus
  );
}
