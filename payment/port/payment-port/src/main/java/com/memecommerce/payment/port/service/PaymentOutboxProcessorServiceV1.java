package com.memecommerce.payment.port.service;

public interface PaymentOutboxProcessorServiceV1 {
  void publishOneToQueue(String outboxId);

  boolean claimForConsume(String outboxId);

  void markDone(String outboxId);

  void markFailed(String outboxId);

  void requeue(String outboxId);
  default void requeue(String outboxId, String errorCode) { requeue(outboxId); }
  default void recoverDueOutbox() {}
}
