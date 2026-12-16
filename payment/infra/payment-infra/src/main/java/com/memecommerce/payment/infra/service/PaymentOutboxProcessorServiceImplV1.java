package com.memecommerce.payment.infra.service;

import com.memecommerce.common.contract.retry.RetryState;
import com.memecommerce.common.contract.retry.RetryTask;
import com.memecommerce.payment.contract.event.PaymentOutboxQueueMessage;
import com.memecommerce.payment.infra.repository.PaymentOutboxDdbAdapterV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import com.memecommerce.payment.port.usecase.result.PaymentOutboxResult;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.sqs.SqsPublishTargets;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboxProcessorServiceImplV1 implements PaymentOutboxProcessorServiceV1 {

  private final Clock clock;
  private final PaymentOutboxDdbAdapterV1 outboxRepository;
  private final SqsEventPublisher sqsPublisher;
  private final String queueUrl;
  private final RetryTaskDdbAdapter retries;
  private final java.util.Map<String, RetryTask> claims =
      new java.util.concurrent.ConcurrentHashMap<>();

  public PaymentOutboxProcessorServiceImplV1(
      Clock clock,
      PaymentOutboxDdbAdapterV1 adapter,
      SqsEventPublisher publisher,
      String queueUrl) {
    this(clock, adapter, publisher, queueUrl, null);
  }

  @Override
  public void publishOneToQueue(String outboxId) {
    if (retries != null) {
      publishDurably(outboxId);
      return;
    }
    if (isBlank(outboxId)) return;

    PaymentOutboxResult currentResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (currentResult == null) return;

    PaymentOutboxQuery current = PaymentOutboxQuery.from(currentResult);
    if (current.getStatus() != PaymentOutboxStatusPort.PENDING) return;

    boolean claimed = outboxRepository.markProcessingIfPending(current, now());
    if (!claimed) return;

    publishProcessingOutbox(toProcessingQuery(current));
  }

  private void publishProcessingOutbox(PaymentOutboxQuery processing) {
    try {
      PaymentOutboxQueueMessage payload =
          PaymentOutboxQueueMessage.of(
              processing.getId(),
              processing.getEventType(),
              processing.getPaymentId(),
              processing.getTargetType(),
              processing.getTargetId(),
              processing.getOrderId(),
              processing.getOrderedSub(),
              processing.getIdempotencyKey());

      final boolean fifo = SqsPublishTargets.isFifoQueueUrl(queueUrl);
      if (fifo) {
        String groupId = SqsPublishTargets.group(payload.eventType(), payload.orderId());
        String dedupId = SqsPublishTargets.dedup(payload.outboxId());
        sqsPublisher.publish(queueUrl, payload, groupId, dedupId);
      } else {
        sqsPublisher.publish(queueUrl, payload);
      }

      outboxRepository.markProcessedIfProcessing(processing, now());

    } catch (RuntimeException e) {
      // 발행 실패는 Stream 재시도에서 다시 선점할 수 있도록 되돌린다.
      outboxRepository.markPendingIfProcessing(processing, now());
      throw e;
    }
  }

  @Override
  public boolean claimForConsume(String outboxId) {
    if (retries != null) return claimDurably(outboxId);
    if (isBlank(outboxId)) return false;

    PaymentOutboxResult currentResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (currentResult == null) return false;

    PaymentOutboxQuery current = PaymentOutboxQuery.from(currentResult);
    if (current.getStatus() == PaymentOutboxStatusPort.DONE) return false;
    if (current.getStatus() == PaymentOutboxStatusPort.FAILED) return false;
    if (current.getStatus() != PaymentOutboxStatusPort.PROCESSED) return false;

    return outboxRepository.markProcessingIfProcessed(current, now());
  }

  @Override
  public void markDone(String outboxId) {
    if (retries != null) {
      try (var cleanup = com.memecommerce.common.contract.retry.ExecutionBudget.cleanup()) {
        RetryTask task = requireClaim(outboxId);
        outboxRepository.finishWithLease(
            outboxId, task.getRetryState().getLeaseToken(), "DONE", now());
        retries.done(task);
        claims.remove(outboxId, task);
        return;
      }
    }
    if (isBlank(outboxId)) return;

    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    outboxRepository.markDoneIfProcessing(processing, now());
  }

  @Override
  public void markFailed(String outboxId) {
    if (retries != null) {
      RetryTask task = requireClaim(outboxId);
      outboxRepository.finishWithLease(
          outboxId, task.getRetryState().getLeaseToken(), "FAILED", now());
      retries.failed(task, "CONSUME_TERMINAL", "결제 후속 처리를 완료할 수 없습니다. 운영자 확인이 필요합니다.", false);
      claims.remove(outboxId, task);
      return;
    }
    if (isBlank(outboxId)) return;

    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    outboxRepository.markFailedIfProcessing(processing, now());
  }

  @Override
  public void requeue(String outboxId) {
    if (retries != null) {
      requeue(outboxId, "CONSUME_FAILED");
      return;
    }
    if (isBlank(outboxId)) return;

    PaymentOutboxResult processingResult = outboxRepository.getOrEmpty(outboxId).orElse(null);
    if (processingResult == null) return;

    PaymentOutboxQuery processing = PaymentOutboxQuery.from(processingResult);
    if (processing.getStatus() != PaymentOutboxStatusPort.PROCESSING) return;

    outboxRepository.markProcessedIfProcessing(processing, now());
  }

  private RetryTask task(String stage, String id) {
    return retries.createIfAbsent(
        RetryTask.of(
            stage + "#" + id, stage, id, RetryState.pending(now(), now().plusSeconds(86400))));
  }

  private void publishDurably(String id) {
    PaymentOutboxResult result =
        outboxRepository
            .getOrEmpty(id)
            .orElseThrow(() -> new IllegalStateException("결제 Outbox가 없습니다."));
    if (result.getStatus() == PaymentOutboxStatusPort.DONE) return;
    RetryTask task = retries.claim(task("PAYMENT_PUBLISH", id).getId());
    if (task.getRetryState().isTerminal()) return;
    try {
      send(PaymentOutboxQuery.from(result));
      // 소비자가 먼저 선점하거나 완료한 상태를 발행자가 덮어쓰지 않는다.
      if (result.getStatus() == PaymentOutboxStatusPort.PENDING)
        outboxRepository.markProcessedIfPending(PaymentOutboxQuery.from(result), now());
      retries.done(task);
    } catch (RuntimeException failure) {
      try {
        retries.failed(task, "QUEUE_PUBLISH_FAILED", "결제 이벤트 발행에 실패했습니다.", true);
      } catch (RuntimeException recordFailure) {
        failure.addSuppressed(recordFailure);
      }
      throw failure;
    }
  }

  private boolean claimDurably(String id) {
    PaymentOutboxResult result =
        outboxRepository
            .getOrEmpty(id)
            .orElseThrow(() -> new IllegalStateException("결제 Outbox가 없습니다."));
    if (result.getStatus() == PaymentOutboxStatusPort.DONE) {
      if (retries.get("PAYMENT_CONSUME#" + id).isPresent())
        retries.completeCommitted("PAYMENT_CONSUME#" + id);
      claims.remove(id);
      return false;
    }
    RetryTask task = retries.claim(task("PAYMENT_CONSUME", id).getId());
    if ("DONE".equals(task.getRetryState().getStatus())) return false;
    if ("FAILED".equals(task.getRetryState().getStatus()))
      throw new IllegalStateException("결제 후속 처리의 재시도 한도를 초과했습니다. 운영자 확인이 필요합니다.");
    try {
      outboxRepository.claimWithLease(PaymentOutboxQuery.from(result), task, now());
      claims.put(id, task);
      return true;
    } catch (RuntimeException failure) {
      retries.failed(task, "OUTBOX_CLAIM_CONFLICT", "결제 이벤트 선점에 실패했습니다.", true);
      throw failure;
    }
  }

  @Override
  public void requeue(String id, String code) {
    if (retries == null) {
      requeue(id);
      return;
    }
    try (var cleanup = com.memecommerce.common.contract.retry.ExecutionBudget.cleanup()) {
      RetryTask task = requireClaim(id);
      // 실패 상태와 지터 시각을 기록하기 전 업무 소유 토큰을 검증한다.
      outboxRepository.finishWithLease(
          id, task.getRetryState().getLeaseToken(), "PROCESSED", now());
      Instant next = retries.failed(task, code, "결제 후속 처리에 실패했습니다. 오류 코드와 운영 로그를 확인하세요.", true);
      claims.remove(id, task);
      if (next.isAfter(Instant.EPOCH))
        throw new com.memecommerce.common.contract.retry.RetryDeferredException(next);
    }
  }

  private RetryTask requireClaim(String id) {
    RetryTask task = claims.get(id);
    if (task == null) throw new IllegalStateException("현재 실행이 결제 이벤트를 선점하지 않았습니다.");
    return task;
  }

  private void send(PaymentOutboxQuery current) {
    var payload =
        PaymentOutboxQueueMessage.of(
            current.getId(),
            current.getEventType(),
            current.getPaymentId(),
            current.getTargetType(),
            current.getTargetId(),
            current.getOrderId(),
            current.getOrderedSub(),
            current.getIdempotencyKey());
    if (SqsPublishTargets.isFifoQueueUrl(queueUrl))
      sqsPublisher.publish(
          queueUrl,
          payload,
          SqsPublishTargets.group(payload.eventType(), payload.orderId()),
          SqsPublishTargets.dedup(payload.outboxId()));
    else sqsPublisher.publish(queueUrl, payload);
  }

  @Override
  public void recoverDueOutbox() {
    if (retries == null) return;
    long started = System.nanoTime();
    for (RetryTask task : retries.due("PAYMENT_PUBLISH", 25)) {
      if (System.nanoTime() - started > java.time.Duration.ofSeconds(20).toNanos()) break;
      try {
        publishDurably(task.getPayload());
      } catch (RuntimeException failure) {
        org.slf4j.LoggerFactory.getLogger(getClass())
            .warn("결제 이벤트 발행 복구 실패 taskId={}", task.getId());
      }
    }
    for (RetryTask task : retries.due("PAYMENT_CONSUME", 25)) {
      if (System.nanoTime() - started > java.time.Duration.ofSeconds(20).toNanos()) break;
      try {
        var result = outboxRepository.getOrEmpty(task.getPayload()).orElseThrow();
        if (result.getStatus() == PaymentOutboxStatusPort.DONE)
          retries.completeCommitted(task.getId());
        else send(PaymentOutboxQuery.from(result));
      } catch (RuntimeException failure) {
        org.slf4j.LoggerFactory.getLogger(getClass()).warn("결제 이벤트 재전달 실패 taskId={}", task.getId());
      }
    }
  }

  private Instant now() {
    return Instant.now(clock);
  }

  private static PaymentOutboxQuery toProcessingQuery(PaymentOutboxQuery current) {
    Long currentVer = current.getVer();
    if (currentVer == null) {
      throw new IllegalStateException("outbox version is required. outboxId=" + current.getId());
    }
    return PaymentOutboxQuery.builder()
        .id(current.getId())
        .eventType(current.getEventType())
        .status(PaymentOutboxStatusPort.PROCESSING)
        .paymentId(current.getPaymentId())
        .targetType(current.getTargetType())
        .targetId(current.getTargetId())
        .orderId(current.getOrderId())
        .orderedSub(current.getOrderedSub())
        .idempotencyKey(current.getIdempotencyKey())
        .ver(currentVer + 1)
        .createdAt(current.getCreatedAt())
        .updatedAt(current.getUpdatedAt())
        .build();
  }

  public static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
