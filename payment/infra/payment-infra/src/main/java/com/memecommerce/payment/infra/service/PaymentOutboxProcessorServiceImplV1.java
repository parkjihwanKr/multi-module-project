package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.port.repository.PaymentOutboxRepositoryV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.usecase.outbox.PublishPaymentOutboxToQueueCommand;
import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import com.memecommerce.payment.port.usecase.sqs.event.PaymentOutboxQueueMessage;
import com.memecommerce.platform.adapters.core.sqs.SqsPublishTargets;
import com.memecommerce.platform.adapters.core.text.Texts;
import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboxProcessorServiceImplV1 implements PaymentOutboxProcessorServiceV1 {

  private final PaymentOutboxRepositoryV1 outboxRepository;
  private final SqsEventPublisher sqsPublisher;
  private final String queueUrl;

  @Override
  public void publishToQueue(PublishPaymentOutboxToQueueCommand command) {
    if (command == null || command.getOutboxIds() == null || command.getOutboxIds().isEmpty()) return;

    List<String> outboxIds = command.getOutboxIds();

    for (String outboxId : outboxIds) {
      if (Texts.isBlank(outboxId)) continue;

      Optional<PaymentOutboxQuery> currentOpt = outboxRepository.getOrEmpty(outboxId);
      if (currentOpt.isEmpty()) continue;

      PaymentOutboxQuery current = currentOpt.get();

      // PENDING만 publish 대상
      if (current.getStatus() != PaymentOutboxStatusPort.PENDING) continue;

      // PENDING -> PROCESSING claim
      boolean claimed = outboxRepository.markProcessingIfPending(current);
      if (!claimed) continue;

      // claim 후 최신 조회
      PaymentOutboxQuery processing = outboxRepository.getOrEmpty(outboxId).orElse(null);
      if (processing == null) continue;
      if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) continue;

      try {
        PaymentOutboxQueueMessage payload = PaymentOutboxQueueMessage.from(processing);

        final boolean fifo = SqsPublishTargets.isFifoQueueUrl(queueUrl);
        if (fifo) {
          // 네 전제(3번): Payment PK가 orderId 기반이므로 orderId 직렬화도 충분히 합리적
          String groupId = SqsPublishTargets.group(payload.eventType(), payload.orderId());
          String dedupId = SqsPublishTargets.dedup(payload.outboxId());
          sqsPublisher.publish(queueUrl, payload, groupId, dedupId);
        } else {
          sqsPublisher.publish(queueUrl, payload);
        }

        // publish 성공 -> DONE
        outboxRepository.markDoneIfProcessing(processing);

      } catch (Exception e) {
        outboxRepository.markFailedIfProcessing(processing);
        throw e;
      }
    }
  }

  @Override
  public boolean claimForConsume(String outboxId) {
    if (Texts.isBlank(outboxId)) return false;

    PaymentOutboxQuery current = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (current == null) return false;

    // 이미 종료 상태면 스킵 (멱등)
    if (current.getStatus() == PaymentOutboxStatusPort.DONE) return false;
    if (current.getStatus() == PaymentOutboxStatusPort.FAILED) return false;

    // 핵심 정책:
    // - PROCESSING이면 "다른 워커가 이미 잡았을 가능성"이 크므로 false
    // - 오직 PENDING -> PROCESSING 전이에 성공한 워커만 후속처리 진행
    if (current.getStatus() != PaymentOutboxStatusPort.PENDING) return false;

    return outboxRepository.markProcessingIfPending(current);
  }

  @Override
  public void markDone(String outboxId) {
    if (Texts.isBlank(outboxId)) return;

    PaymentOutboxQuery processing = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processing == null) return;
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    outboxRepository.markDoneIfProcessing(processing);
  }

  @Override
  public void markFailed(String outboxId) {
    if (Texts.isBlank(outboxId)) return;

    PaymentOutboxQuery processing = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processing == null) return;
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    outboxRepository.markFailedIfProcessing(processing);
  }

}
