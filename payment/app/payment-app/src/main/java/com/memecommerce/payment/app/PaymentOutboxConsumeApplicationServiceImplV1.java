package com.memecommerce.payment.app;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.port.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;
import com.memecommerce.payment.port.usecase.outbox.PublishPaymentOutboxToQueueCommand;
import com.memecommerce.payment.port.usecase.sqs.event.ConsumePaymentOutboxEvent;
import com.memecommerce.payment.port.usecase.sqs.event.EventType;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboxConsumeApplicationServiceImplV1
    implements PaymentEventApplicationServiceV1 {

  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService;

  @Override
  public void publishToQueue(PublishPaymentOutboxToQueueCommand cmd) {
    if (cmd.getOutboxIds() == null || cmd.getOutboxIds().isEmpty()) return;

    for (String outboxId : cmd.getOutboxIds()) {
      paymentOutboxProcessorService.publishOneToQueue(outboxId);
    }
  }

  @Override
  public void consume(ConsumePaymentOutboxCommand cmd) {
    for (ConsumePaymentOutboxEvent event : cmd.getEvents()) {
      consumeOne(event);
    }
  }

  private void consumeOne(ConsumePaymentOutboxEvent event) {
    EventType eventType = EventType.from(event.getEventType());
    if (eventType != EventType.PAYMENT_CONFIRMED) return;

    String outboxId = event.getOutboxId();
    String paymentId = event.getPaymentId();

    boolean claimed = paymentOutboxProcessorService.claimForConsume(outboxId);
    if (!claimed) return;

    try {
      paymentCommandService.confirmAsync(paymentId, outboxId);
      paymentOutboxProcessorService.markDone(outboxId);

    } catch (PaymentCustomException | IllegalArgumentException | IllegalStateException e) {
      paymentOutboxProcessorService.requeue(outboxId);
      throw e;
    } catch (RuntimeException e) {
      paymentOutboxProcessorService.markFailed(outboxId);
      throw e;
    }
  }
}
