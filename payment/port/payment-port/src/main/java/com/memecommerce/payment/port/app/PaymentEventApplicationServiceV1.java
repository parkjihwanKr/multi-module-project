package com.memecommerce.payment.port.app;

import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;
import com.memecommerce.payment.port.usecase.outbox.PublishPaymentOutboxToQueueCommand;

public interface PaymentEventApplicationServiceV1 {
  void publishToQueue(PublishPaymentOutboxToQueueCommand cmd);
  void consume(ConsumePaymentOutboxCommand cmd);
}
