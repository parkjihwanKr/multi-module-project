package com.memecommerce.payment.contract.app;

import com.memecommerce.payment.contract.usecase.request.ConsumePaymentOutboxRequest;
import com.memecommerce.payment.contract.usecase.request.PublishPaymentOutboxToQueueRequest;

public interface PaymentEventApplicationServiceV1 {
  default void recoverDueOutbox() {}
  void publishToQueue(PublishPaymentOutboxToQueueRequest request);

  void consume(ConsumePaymentOutboxRequest request);
}
