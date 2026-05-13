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
    // 1) Outbox ID ê²€ì¦?
    if (Texts.isBlank(outboxId)) return;

    // 2) ?„ì¬ Outbox ì¡°íšŒ
    PaymentOutboxResult currentResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (currentResult == null) return;

    // 3) PENDING ?íƒœ?¸ì? ?•ì¸
    PaymentOutboxQuery current = PaymentOutboxQuery.from(currentResult);
    if (current.getStatus() != PaymentOutboxStatusPort.PENDING) return;

    // 4) PENDING ?íƒœ??ê²½ìš° PROCESSING?¼ë¡œ ? ì 
    boolean claimed = outboxRepository.markProcessingIfPending(current, now());
    if (!claimed) return;

    // 5) ? ì  ?´í›„ ìµœì‹  Outbox ?¬ì¡°??
    PaymentOutboxResult processingResult =
        outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 6) PROCESSING ?íƒœ?¸ì? ?¬í™•??
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 7) PROCESSING Outboxë¥?Queueë¡?ë°œí–‰
    publishProcessingOutbox(processing);
  }

  private void publishProcessingOutbox(PaymentOutboxQuery processing) {
    try {
      // 1) Outbox ?•ë³´ë¥?SQS ë©”ì‹œì§€ payloadë¡?ë³€??
      PaymentOutboxQueueMessage payload = PaymentOutboxQueueMessage.from(processing);

      // 2) Queue ?€?…ì— ?°ë¼ ?¼ë°˜ Queue ?ëŠ” FIFO Queueë¡?ë°œí–‰
      final boolean fifo = SqsPublishTargets.isFifoQueueUrl(queueUrl);
      if (fifo) {
        String groupId = SqsPublishTargets.group(payload.eventType(), payload.orderId());
        String dedupId = SqsPublishTargets.dedup(payload.outboxId());
        sqsPublisher.publish(queueUrl, payload, groupId, dedupId);
      } else {
        sqsPublisher.publish(queueUrl, payload);
      }

      // 3) Queue ë°œí–‰ ?±ê³µ ??PROCESSED ?íƒœë¡?ë³€ê²?
      outboxRepository.markProcessedIfProcessing(processing, now());

    } catch (RuntimeException e) {
      // 4) Queue ë°œí–‰ ?¤íŒ¨ ??FAILED ?íƒœë¡?ë³€ê²?
      outboxRepository.markFailedIfProcessing(processing, now());
      throw e;
    }
  }

  @Override
  public boolean claimForConsume(String outboxId) {
    // 1) Outbox ID ê²€ì¦?
    if (Texts.isBlank(outboxId)) return false;

    // 2) ?„ì¬ Outbox ì¡°íšŒ
    PaymentOutboxResult currentResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (currentResult == null) return false;

    // 3) Consume ê°€?¥í•œ PROCESSED ?íƒœ?¸ì? ?•ì¸
    PaymentOutboxQuery current = PaymentOutboxQuery.from(currentResult);
    if (current.getStatus() == PaymentOutboxStatusPort.DONE) return false;
    if (current.getStatus() == PaymentOutboxStatusPort.FAILED) return false;
    if (current.getStatus() != PaymentOutboxStatusPort.PROCESSED) return false;

    // 4) PROCESSED ?íƒœ??ê²½ìš° PROCESSING?¼ë¡œ ? ì 
    return outboxRepository.markProcessingIfProcessed(current, now());
  }

  @Override
  public void markDone(String outboxId) {
    // 1) Outbox ID ê²€ì¦?
    if (Texts.isBlank(outboxId)) return;

    // 2) ?„ì¬ Outbox ì¡°íšŒ
    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 3) PROCESSING ?íƒœ?¸ì? ?•ì¸
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 4) ?„ì† ì²˜ë¦¬ ?±ê³µ ??DONE ?íƒœë¡?ë³€ê²?
    outboxRepository.markDoneIfProcessing(processing, now());
  }

  @Override
  public void markFailed(String outboxId) {
    // 1) Outbox ID ê²€ì¦?
    if (Texts.isBlank(outboxId)) return;

    // 2) ?„ì¬ Outbox ì¡°íšŒ
    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 3) PROCESSING ?íƒœ?¸ì? ?•ì¸
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 4) ?„ì† ì²˜ë¦¬ ?¤íŒ¨ ??FAILED ?íƒœë¡?ë³€ê²?
    outboxRepository.markFailedIfProcessing(processing, now());
  }

  @Override
  public void requeue(String outboxId) {
    // 1) Outbox ID ê²€ì¦?
    if (Texts.isBlank(outboxId)) return;

    // 2) ?„ì¬ Outbox ì¡°íšŒ
    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 3) PROCESSING ?íƒœ?¸ì? ?•ì¸
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 4) ?¬ì²˜ë¦¬ë? ?„í•´ PROCESSED ?íƒœë¡??˜ëŒë¦?
    outboxRepository.markProcessedIfProcessing(processing, now());
  }

  private Instant now() {
    return Instant.now(clock);
  }
}