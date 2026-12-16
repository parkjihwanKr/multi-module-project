package com.memecommerce.order.infra.prepare.queue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.contract.retry.ExecutionBudget;
import com.memecommerce.common.contract.retry.RetryDeferredException;
import com.memecommerce.common.contract.retry.RetryTask;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.prepare.mapper.ProductOrderQueueDdbRequestMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

public final class ProductOrderQueueAdapter implements ProductOrderQueuePort {
  private final DynamoDbClient ddb;
  private final SqsClient sqs;
  private final ObjectMapper mapper;
  private final String table;
  private final String queueUrl;
  private final Clock clock;
  private final OrderQueueRetryServiceImplV1 retries;

  public ProductOrderQueueAdapter(
      DynamoDbClient ddb,
      SqsClient sqs,
      ObjectMapper mapper,
      String table,
      String queueUrl,
      Clock clock) {
    this(ddb, sqs, mapper, table, queueUrl, clock, null);
  }

  public ProductOrderQueueAdapter(DynamoDbClient ddb, SqsClient sqs, ObjectMapper mapper,
      String table, String queueUrl, Clock clock, OrderQueueRetryServiceImplV1 retries) {
    this.ddb = ddb;
    this.sqs = sqs;
    this.mapper = mapper;
    this.table = table;
    this.queueUrl = queueUrl;
    this.clock = clock;
    this.retries = retries;
  }

  @Override
  public QueuedProductOrderStatus enqueue(QueuedProductOrder order) {
    if (retries != null) return enqueueDurably(order);
    String fingerprint = fingerprint(order.orderedSub() + "\n" + order.requestBody());
    try {
      ddb.putItem(
          ProductOrderQueueDdbRequestMapper.buildEnqueuePutItem(this.table, order, fingerprint, this.clock));
    } catch (ConditionalCheckFailedException duplicate) {
      Map<String, AttributeValue> saved = read(order.requestId());
      if (!order.orderedSub().equals(value(saved, OrderDdbSchema.FIELD_ORDERED_SUB))
          || !fingerprint.equals(value(saved, OrderDdbSchema.FIELD_FINGERPRINT))) {
        throw OrderCustomException.invalidArgument("같은 Idempotency-Key로 다른 주문을 접수할 수 없습니다.");
      }
      if (!"PUBLISH_FAILED".equals(value(saved, OrderDdbSchema.FIELD_STATUS))) return status(saved);

      // 1) 실패한 전송만 같은 키로 재시도한다.
      ddb.updateItem(
          ProductOrderQueueDdbRequestMapper.buildEnqueueUpdateItem(this.table, order));
    }

    try {
      sqs.sendMessage(
          SendMessageRequest.builder()
              .queueUrl(queueUrl)
              .messageGroupId(order.productId())
              .messageDeduplicationId(order.requestId())
              .messageBody(serialize(order))
              .build());
    } catch (RuntimeException failure) {
      try {
        ddb.updateItem(
            ProductOrderQueueDdbRequestMapper.buildEnqueueUpdateItem2(this.table, order));
      } catch (RuntimeException updateFailure) {
        failure.addSuppressed(updateFailure);
      }
      throw OrderCustomException.operationFailed("주문 대기열 전송에 실패했습니다.", failure);
    }

    // 2) 큐 전송 성공 후에만 접수 완료로 표시한다.
    try {
      ddb.updateItem(
          ProductOrderQueueDdbRequestMapper.buildEnqueueUpdateItem3(this.table, order));
    } catch (ConditionalCheckFailedException processedAlready) {
      // 소비자가 접수 상태보다 먼저 결과를 기록할 수 있다.
    }
    return getStatus(order.requestId(), order.orderedSub()).orElseThrow(() -> OrderCustomException.operationFailed("주문 접수 상태가 없습니다."));
  }

  private QueuedProductOrderStatus enqueueDurably(QueuedProductOrder order) {
    String fingerprint = fingerprint(order.orderedSub() + "\n" + order.requestBody());
    try {
      // 1) 접수와 재발행 가능한 작업을 같은 트랜잭션으로 저장한다.
      ddb.transactWriteItems(ProductOrderQueueDdbRequestMapper.buildEnqueueDurablyTransactWriteItems(this.table, order, fingerprint, this.clock, retries.initialPut(order)));
    } catch (TransactionCanceledException duplicate) {
      Map<String, AttributeValue> saved = read(order.requestId());
      if (saved.isEmpty()) throw duplicate;
      if (!order.orderedSub().equals(value(saved, OrderDdbSchema.FIELD_ORDERED_SUB)) || !fingerprint.equals(value(saved, OrderDdbSchema.FIELD_FINGERPRINT)))
        throw OrderCustomException.invalidArgument("같은 Idempotency-Key로 다른 주문을 접수할 수 없습니다.");
    }
    RetryTask task = retries.claim("ORDER_PUBLISH", order);
    Map<String, AttributeValue> receipt = read(order.requestId());
    if (Set.of("SUCCEEDED", "FAILED").contains(value(receipt, OrderDdbSchema.FIELD_STATUS))) {
      if (!task.getRetryState().isTerminal()) retries.done(task);
      return status(receipt);
    }
    if (task.getRetryState().isTerminal()) {
      if ("FAILED".equals(task.getRetryState().getStatus())) failed(order.requestId(), order.orderedSub(), "PUBLISH_EXHAUSTED");
      return getStatus(order.requestId(), order.orderedSub()).orElseThrow();
    }
    try {
      sqs.sendMessage(SendMessageRequest.builder().queueUrl(queueUrl).messageGroupId(order.productId())
          .messageDeduplicationId(order.requestId()).messageBody(serialize(order)).build());
      // 2) 먼저 완료된 소비자의 결과를 발행자가 덮어쓰지 않는다.
      try {
        ddb.updateItem(ProductOrderQueueDdbRequestMapper.buildEnqueueDurablyUpdateItem(this.table, order));
      } catch (ConditionalCheckFailedException consumed) { /* 소비 완료 결과를 유지한다. */ }
      retries.done(task);
    } catch (RuntimeException failure) {
      try { retries.failed(task, "QUEUE_PUBLISH_FAILED", true); }
      catch (RuntimeException recordFailure) { failure.addSuppressed(recordFailure); }
      throw OrderCustomException.operationFailed("주문 대기열 전송에 실패했습니다. 같은 키로 다시 확인하세요.", failure);
    }
    return getStatus(order.requestId(), order.orderedSub()).orElseThrow();
  }

  @Override public RetryTask claimProcessing(QueuedProductOrder order) {
    return retries == null ? null : retries.claim("ORDER_PREPARE", order);
  }
  @Override public void retryProcessing(RetryTask task, String code, boolean retryable) {
    if (task != null) {
      Instant next = retries.failed(task, code, retryable);
      if (retryable && next.isAfter(Instant.EPOCH))
        throw new RetryDeferredException(next);
    }
  }
  @Override public void completeProcessing(RetryTask task) { if (task != null) retries.done(task); }
  @Override public void confirmProcessingCompleted(QueuedProductOrder order) {
    if (retries != null) retries.confirmProcessingCompleted(order);
  }
  @Override public void recoverPendingPublishes() {
    if (retries == null) return;
    for (QueuedProductOrder order : retries.duePublishes()) {
      try { enqueue(order); }
      catch (RuntimeException failure) { LoggerFactory.getLogger(getClass()).warn("주문 발행 복구 실패 requestId={}", order.requestId()); }
    }
  }

  @Override
  public Optional<QueuedProductOrderStatus> getStatus(String requestId, String orderedSub) {
    Map<String, AttributeValue> item = read(requestId);
    if (item.isEmpty() || !orderedSub.equals(value(item, OrderDdbSchema.FIELD_ORDERED_SUB))) return Optional.empty();
    return Optional.of(status(item));
  }

  @Override
  public void succeeded(String requestId, String orderedSub, String orderId) {
    QueuedProductOrderStatus current = getStatus(requestId, orderedSub).orElseThrow(() -> OrderCustomException.operationFailed("주문 접수 상태가 없습니다."));
    if ("SUCCEEDED".equals(current.status())) {
      if (!orderId.equals(current.orderId()))
        throw OrderCustomException.operationFailed("이미 다른 주문으로 처리된 접수입니다.");
      return;
    }
    updateResult(requestId, orderedSub, "SUCCEEDED", OrderDdbSchema.FIELD_ORDER_ID, orderId);
  }

  @Override
  public void failed(String requestId, String orderedSub, String errorCode) {
    updateResult(requestId, orderedSub, "FAILED", OrderDdbSchema.FIELD_ERROR_CODE, errorCode);
  }

  private void updateResult(
      String requestId, String orderedSub, String next, String field, String value) {
    try (var cleanup = ExecutionBudget.cleanup()) {
    ddb.updateItem(
        ProductOrderQueueDdbRequestMapper.buildUpdateResultUpdateItem(this.table, requestId, next, field, orderedSub, value));
    }
  }

  private Map<String, AttributeValue> read(String requestId) {
    return ddb.getItem(
            ProductOrderQueueDdbRequestMapper.buildReadGetItem(this.table, requestId))
        .item();
  }

  private static QueuedProductOrderStatus status(Map<String, AttributeValue> item) {
    return new QueuedProductOrderStatus(
        value(item, OrderDdbSchema.FIELD_REQUEST_ID),
        value(item, OrderDdbSchema.FIELD_STATUS),
        value(item, OrderDdbSchema.FIELD_ORDER_ID),
        value(item, OrderDdbSchema.FIELD_ERROR_CODE));
  }

  private static String value(Map<String, AttributeValue> item, String name) {
    AttributeValue attribute = item.get(name);
    return attribute == null ? null : attribute.s();
  }

  private String serialize(QueuedProductOrder order) {
    try {
      return mapper.writeValueAsString(order);
    } catch (JsonProcessingException exception) {
      throw OrderCustomException.invalidArgument("주문 대기열 메시지를 직렬화할 수 없습니다.", exception);
    }
  }

  private static String fingerprint(String value) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException exception) {
      throw OrderCustomException.operationFailed(exception);
    }
  }

}
