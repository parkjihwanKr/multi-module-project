package com.memecommerce.payment.port.service;

import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;
import com.memecommerce.payment.port.usecase.outbox.PublishPaymentOutboxToQueueCommand;

public interface PaymentOutboxProcessorServiceV1 {
  void publishToQueue(PublishPaymentOutboxToQueueCommand command);
  /**
   * 소비(후속 처리) 시작을 위한 멱등 claim.
   *
   * @return true  -> 이번 워커가 PENDING -> PROCESSING 전이에 성공 (후속 처리 진행해도 됨)
   *         false -> 이미 처리됨(DONE/FAILED) 또는 다른 워커가 처리중(PROCESSING) 또는 존재하지 않음
   */
  boolean claimForConsume(String outboxId);

  /**
   * 후속 처리 성공 시 DONE 전이
   * - PROCESSING 상태일 때만 DONE으로 전이(optimistic lock)
   */
  void markDone(String outboxId);

  /**
   * 후속 처리 실패 시 FAILED 전이
   * - PROCESSING 상태일 때만 FAILED로 전이(optimistic lock)
   */
  void markFailed(String outboxId);
  void requeue(String outboxId);
}
