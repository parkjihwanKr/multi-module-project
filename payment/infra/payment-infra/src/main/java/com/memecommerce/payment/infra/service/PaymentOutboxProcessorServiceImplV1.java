package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.port.repository.PaymentOutboxRepositoryV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import com.memecommerce.payment.port.usecase.result.PaymentOutboxResult;
import com.memecommerce.payment.port.usecase.sqs.event.PaymentOutboxQueueMessage;
import com.memecommerce.platform.core.sqs.SqsPublishTargets;
import com.memecommerce.platform.core.text.Texts;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboxProcessorServiceImplV1 implements PaymentOutboxProcessorServiceV1 {

  private final Clock clock;
  private final PaymentOutboxRepositoryV1 outboxRepository;
  private final SqsEventPublisher sqsPublisher;
  private final String queueUrl;

  @Override
  public void publishOneToQueue(String outboxId) {
    // 
    if (Texts.isBlank(outboxId)) return;

    // 
    PaymentOutboxResult currentResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (currentResult == null) return;

    // 
    PaymentOutboxQuery current = PaymentOutboxQuery.from(currentResult);
    if (current.getStatus() != PaymentOutboxStatusPort.PENDING) return;

    // 
    boolean claimed = outboxRepository.markProcessingIfPending(current, now());
    if (!claimed) return;

    // 
    PaymentOutboxResult processingResult =
        outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 
    publishProcessingOutbox(processing);
  }

  private void publishProcessingOutbox(PaymentOutboxQuery processing) {
    try {
      // 
      PaymentOutboxQueueMessage payload = PaymentOutboxQueueMessage.from(processing);

      // 
      final boolean fifo = SqsPublishTargets.isFifoQueueUrl(queueUrl);
      if (fifo) {
        String groupId = SqsPublishTargets.group(payload.eventType(), payload.orderId());
        String dedupId = SqsPublishTargets.dedup(payload.outboxId());
        sqsPublisher.publish(queueUrl, payload, groupId, dedupId);
      } else {
        sqsPublisher.publish(queueUrl, payload);
      }

      // 
      outboxRepository.markProcessedIfProcessing(processing, now());

    } catch (RuntimeException e) {
      // 
      outboxRepository.markFailedIfProcessing(processing, now());
      throw e;
    }
  }

  @Override
  public boolean claimForConsume(String outboxId) {
    // 
    if (Texts.isBlank(outboxId)) return false;

    // 
    PaymentOutboxResult currentResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (currentResult == null) return false;

    // 
    PaymentOutboxQuery current = PaymentOutboxQuery.from(currentResult);
    if (current.getStatus() == PaymentOutboxStatusPort.DONE) return false;
    if (current.getStatus() == PaymentOutboxStatusPort.FAILED) return false;
    if (current.getStatus() != PaymentOutboxStatusPort.PROCESSED) return false;

    // 
    return outboxRepository.markProcessingIfProcessed(current, now());
  }

  @Override
  public void markDone(String outboxId) {
    // 
    if (Texts.isBlank(outboxId)) return;

    // 
    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 
    outboxRepository.markDoneIfProcessing(processing, now());
  }

  @Override
  public void markFailed(String outboxId) {
    // 
    if (Texts.isBlank(outboxId)) return;

    // 
    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 
    outboxRepository.markFailedIfProcessing(processing, now());
  }

  @Override
  public void requeue(String outboxId) {
    // 
    if (Texts.isBlank(outboxId)) return;

    // 
    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 
    outboxRepository.markProcessedIfProcessing(processing, now());
  }

  private Instant now() {
    return Instant.now(clock);
  }
}