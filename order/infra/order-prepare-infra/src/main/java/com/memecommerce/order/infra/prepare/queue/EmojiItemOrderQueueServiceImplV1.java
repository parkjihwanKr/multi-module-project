package com.memecommerce.order.infra.prepare.queue;

import static com.memecommerce.order.infra.prepare.queue.OrderQueueReceiptDdbAdapterV1.status;
import static com.memecommerce.order.infra.prepare.queue.OrderQueueReceiptDdbAdapterV1.value;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.contract.retry.ExecutionBudget;
import com.memecommerce.common.contract.retry.RetryDeferredException;
import com.memecommerce.common.contract.retry.RetryState;
import com.memecommerce.common.contract.retry.RetryTask;
import com.memecommerce.order.contract.queue.EmojiItemOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrder;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

/** 같은 Order BC의 접수·전송·재시도 leaf adapter를 직접 조합한다. */
@RequiredArgsConstructor
public final class EmojiItemOrderQueueServiceImplV1 implements EmojiItemOrderQueuePort {
  private final OrderQueueReceiptDdbAdapterV1 receipts;
  private final OrderQueueSqsAdapterV1 messages;
  private final RetryTaskDdbAdapter retries;
  private final Clock clock;
  private final ObjectMapper mapper;

  public QueuedEmojiItemOrderStatus enqueue(QueuedEmojiItemOrder order) {
    String fingerprint = fingerprint(order.orderedSub() + "\n" + order.requestBody());
    try {
      receipts.create(order.requestId(), order.orderedSub(), order.emojiItemKey(), fingerprint,
          clock.instant().plusSeconds(604800).getEpochSecond(), retries.initialPut(task("ORDER_PUBLISH", order)));
    } catch (TransactionCanceledException duplicate) {
      var saved = receipts.get(order.requestId());
      if (saved.isEmpty()) throw duplicate;
      if (!order.orderedSub().equals(value(saved, "orderedSub")) || !fingerprint.equals(value(saved, "fingerprint")))
        throw OrderCustomException.invalidArgument("같은 Idempotency-Key로 다른 주문을 접수할 수 없습니다.");
    }
    RetryTask task = claim("ORDER_PUBLISH", order);
    var receipt = receipts.get(order.requestId());
    if ("SUCCEEDED".equals(value(receipt, "status")) || "FAILED".equals(value(receipt, "status"))) {
      if (!task.getRetryState().isTerminal()) retries.done(task);
      return status(receipt);
    }
    if (task.getRetryState().isTerminal()) {
      if ("FAILED".equals(task.getRetryState().getStatus())) failed(order.requestId(), order.orderedSub(), "PUBLISH_EXHAUSTED");
      return getStatus(order.requestId(), order.orderedSub()).orElseThrow();
    }
    try {
      messages.publish(order.requestId(), order.emojiItemKey(), serialize(order));
      receipts.queued(order.requestId());
      retries.done(task);
    } catch (RuntimeException failure) {
      try { retries.failed(task, "QUEUE_PUBLISH_FAILED", "주문 대기열 전송에 실패했습니다.", true); }
      catch (RuntimeException recordFailure) { failure.addSuppressed(recordFailure); }
      throw OrderCustomException.operationFailed("주문 대기열 전송에 실패했습니다. 같은 키로 다시 확인하세요.", failure);
    }
    return getStatus(order.requestId(), order.orderedSub()).orElseThrow();
  }
  private RetryTask task(String stage, QueuedEmojiItemOrder order) {
    return RetryTask.of(stage + "#" + order.requestId(), stage, serialize(order),
        RetryState.pending(clock.instant(), clock.instant().plus(Duration.ofHours(1))));
  }
  private RetryTask claim(String stage, QueuedEmojiItemOrder order) {
    return retries.claim(retries.createIfAbsent(task(stage, order)).getId());
  }
  public RetryTask claimProcessing(QueuedEmojiItemOrder order) { return claim("ORDER_PREPARE", order); }
  public void retryProcessing(RetryTask task, String code, boolean retryable) {
    if (task == null) return;
    Instant next = retries.failed(task, code, "주문 처리에 실패했습니다.", retryable);
    if (retryable && next.isAfter(Instant.EPOCH)) throw new RetryDeferredException(next);
  }
  public void completeProcessing(RetryTask task) { if (task != null) retries.done(task); }
  public void confirmProcessingCompleted(QueuedEmojiItemOrder order) {
    String id = "ORDER_PREPARE#" + order.requestId();
    if (retries.get(id).isPresent()) retries.completeCommitted(id);
  }
  public void recoverPendingPublishes() {
    for (RetryTask task : retries.due("ORDER_PUBLISH", 100)) {
      try { enqueue(mapper.readValue(task.getPayload(), QueuedEmojiItemOrder.class)); }
      catch (Exception failure) { LoggerFactory.getLogger(getClass()).warn("주문 발행 복구 실패 taskId={}", task.getId(), failure); }
    }
  }
  public Optional<QueuedEmojiItemOrderStatus> getStatus(String id, String sub) {
    return receipts.getEmojiItemStatus(id, sub);
  }
  public void succeeded(String id, String sub, String orderId) {
    var current = getStatus(id, sub).orElseThrow(() -> OrderCustomException.operationFailed("주문 접수 상태가 없습니다."));
    if ("SUCCEEDED".equals(current.status())) {
      if (!orderId.equals(current.orderId())) throw OrderCustomException.operationFailed("이미 다른 주문으로 처리된 접수입니다.");
      return;
    }
    try (var cleanup = ExecutionBudget.cleanup()) { receipts.result(id, sub, "SUCCEEDED", "orderId", orderId); }
  }
  public void failed(String id, String sub, String code) {
    try (var cleanup = ExecutionBudget.cleanup()) { receipts.result(id, sub, "FAILED", "errorCode", code); }
  }
  private String serialize(QueuedEmojiItemOrder order) {
    try { return mapper.writeValueAsString(order); }
    catch (Exception exception) { throw OrderCustomException.invalidArgument("주문 메시지를 직렬화할 수 없습니다.", exception); }
  }
  private static String fingerprint(String value) {
    try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
    catch (Exception exception) { throw new IllegalStateException("주문 지문을 생성할 수 없습니다.", exception); }
  }
}
