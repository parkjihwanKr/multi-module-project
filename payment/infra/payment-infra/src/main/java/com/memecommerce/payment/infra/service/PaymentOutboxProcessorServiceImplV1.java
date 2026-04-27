package com.memecommerce.payment.infra.service;

import com.memecommerce.payment.port.repository.PaymentOutboxRepositoryV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import com.memecommerce.payment.port.usecase.result.PaymentOutboxResult;
import com.memecommerce.payment.port.usecase.sqs.event.PaymentOutboxQueueMessage;
import com.memecommerce.platform.adapters.core.sqs.SqsPublishTargets;
import com.memecommerce.platform.adapters.core.text.Texts;
import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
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
    // 1) Outbox ID 검증
    if (Texts.isBlank(outboxId)) return;

    // 2) 현재 Outbox 조회
    PaymentOutboxResult currentResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (currentResult == null) return;

    // 3) PENDING 상태인지 확인
    PaymentOutboxQuery current = PaymentOutboxQuery.from(currentResult);
    if (current.getStatus() != PaymentOutboxStatusPort.PENDING) return;

    // 4) PENDING 상태인 경우 PROCESSING으로 선점
    boolean claimed = outboxRepository.markProcessingIfPending(current, now());
    if (!claimed) return;

    // 5) 선점 이후 최신 Outbox 재조회
    PaymentOutboxResult processingResult =
        outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 6) PROCESSING 상태인지 재확인
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 7) PROCESSING Outbox를 Queue로 발행
    publishProcessingOutbox(processing);
  }

  private void publishProcessingOutbox(PaymentOutboxQuery processing) {
    try {
      // 1) Outbox 정보를 SQS 메시지 payload로 변환
      PaymentOutboxQueueMessage payload = PaymentOutboxQueueMessage.from(processing);

      // 2) Queue 타입에 따라 일반 Queue 또는 FIFO Queue로 발행
      final boolean fifo = SqsPublishTargets.isFifoQueueUrl(queueUrl);
      if (fifo) {
        String groupId = SqsPublishTargets.group(payload.eventType(), payload.orderId());
        String dedupId = SqsPublishTargets.dedup(payload.outboxId());
        sqsPublisher.publish(queueUrl, payload, groupId, dedupId);
      } else {
        sqsPublisher.publish(queueUrl, payload);
      }

      // 3) Queue 발행 성공 시 PROCESSED 상태로 변경
      outboxRepository.markProcessedIfProcessing(processing, now());

    } catch (RuntimeException e) {
      // 4) Queue 발행 실패 시 FAILED 상태로 변경
      outboxRepository.markFailedIfProcessing(processing, now());
      throw e;
    }
  }

  @Override
  public boolean claimForConsume(String outboxId) {
    // 1) Outbox ID 검증
    if (Texts.isBlank(outboxId)) return false;

    // 2) 현재 Outbox 조회
    PaymentOutboxResult currentResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (currentResult == null) return false;

    // 3) Consume 가능한 PROCESSED 상태인지 확인
    PaymentOutboxQuery current = PaymentOutboxQuery.from(currentResult);
    if (current.getStatus() == PaymentOutboxStatusPort.DONE) return false;
    if (current.getStatus() == PaymentOutboxStatusPort.FAILED) return false;
    if (current.getStatus() != PaymentOutboxStatusPort.PROCESSED) return false;

    // 4) PROCESSED 상태인 경우 PROCESSING으로 선점
    return outboxRepository.markProcessingIfProcessed(current, now());
  }

  @Override
  public void markDone(String outboxId) {
    // 1) Outbox ID 검증
    if (Texts.isBlank(outboxId)) return;

    // 2) 현재 Outbox 조회
    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 3) PROCESSING 상태인지 확인
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 4) 후속 처리 성공 시 DONE 상태로 변경
    outboxRepository.markDoneIfProcessing(processing, now());
  }

  @Override
  public void markFailed(String outboxId) {
    // 1) Outbox ID 검증
    if (Texts.isBlank(outboxId)) return;

    // 2) 현재 Outbox 조회
    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 3) PROCESSING 상태인지 확인
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 4) 후속 처리 실패 시 FAILED 상태로 변경
    outboxRepository.markFailedIfProcessing(processing, now());
  }

  @Override
  public void requeue(String outboxId) {
    // 1) Outbox ID 검증
    if (Texts.isBlank(outboxId)) return;

    // 2) 현재 Outbox 조회
    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    // 3) PROCESSING 상태인지 확인
    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    // 4) 재처리를 위해 PROCESSED 상태로 되돌림
    outboxRepository.markProcessedIfProcessing(processing, now());
  }

  private Instant now() {
    return Instant.now(clock);
  }
}