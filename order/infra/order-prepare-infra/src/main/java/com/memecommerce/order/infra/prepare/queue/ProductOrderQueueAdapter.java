package com.memecommerce.order.infra.prepare.queue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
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

  public ProductOrderQueueAdapter(
      DynamoDbClient ddb,
      SqsClient sqs,
      ObjectMapper mapper,
      String table,
      String queueUrl,
      Clock clock) {
    this.ddb = ddb;
    this.sqs = sqs;
    this.mapper = mapper;
    this.table = table;
    this.queueUrl = queueUrl;
    this.clock = clock;
  }

  @Override
  public QueuedProductOrderStatus enqueue(QueuedProductOrder order) {
    String fingerprint = fingerprint(order.orderedSub() + "\n" + order.requestBody());
    try {
      ddb.putItem(
          PutItemRequest.builder()
              .tableName(table)
              .item(
                  Map.of(
                      "requestId",
                      s(order.requestId()),
                      "orderedSub",
                      s(order.orderedSub()),
                      "productId",
                      s(order.productId()),
                      "fingerprint",
                      s(fingerprint),
                      "status",
                      s("SUBMITTING"),
                      "ttl",
                      n(clock.instant().plusSeconds(604800).getEpochSecond())))
              .conditionExpression("attribute_not_exists(requestId)")
              .build());
    } catch (ConditionalCheckFailedException duplicate) {
      Map<String, AttributeValue> saved = read(order.requestId());
      if (!order.orderedSub().equals(value(saved, "orderedSub"))
          || !fingerprint.equals(value(saved, "fingerprint"))) {
        throw OrderCustomException.invalidArgument("같은 Idempotency-Key로 다른 주문을 접수할 수 없습니다.");
      }
      if (!"PUBLISH_FAILED".equals(value(saved, "status"))) return status(saved);

      // 1) 실패한 전송만 같은 키로 재시도한다.
      ddb.updateItem(
          UpdateItemRequest.builder()
              .tableName(table)
              .key(Map.of("requestId", s(order.requestId())))
              .conditionExpression("#status = :failed")
              .updateExpression("SET #status = :submitting")
              .expressionAttributeNames(Map.of("#status", "status"))
              .expressionAttributeValues(
                  Map.of(":failed", s("PUBLISH_FAILED"), ":submitting", s("SUBMITTING")))
              .build());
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
            UpdateItemRequest.builder()
                .tableName(table)
                .key(Map.of("requestId", s(order.requestId())))
                .conditionExpression("#status = :submitting")
                .updateExpression("SET #status = :failed")
                .expressionAttributeNames(Map.of("#status", "status"))
                .expressionAttributeValues(
                    Map.of(":submitting", s("SUBMITTING"), ":failed", s("PUBLISH_FAILED")))
                .build());
      } catch (RuntimeException updateFailure) {
        failure.addSuppressed(updateFailure);
      }
      throw failure;
    }

    // 2) 큐 전송 성공 후에만 접수 완료로 표시한다.
    try {
      ddb.updateItem(
          UpdateItemRequest.builder()
              .tableName(table)
              .key(Map.of("requestId", s(order.requestId())))
              .conditionExpression("#status = :submitting")
              .updateExpression("SET #status = :queued")
              .expressionAttributeNames(Map.of("#status", "status"))
              .expressionAttributeValues(
                  Map.of(":submitting", s("SUBMITTING"), ":queued", s("QUEUED")))
              .build());
    } catch (ConditionalCheckFailedException processedAlready) {
      // 소비자가 접수 상태보다 먼저 결과를 기록할 수 있다.
    }
    return getStatus(order.requestId(), order.orderedSub()).orElseThrow();
  }

  @Override
  public Optional<QueuedProductOrderStatus> getStatus(String requestId, String orderedSub) {
    Map<String, AttributeValue> item = read(requestId);
    if (item.isEmpty() || !orderedSub.equals(value(item, "orderedSub"))) return Optional.empty();
    return Optional.of(status(item));
  }

  @Override
  public void succeeded(String requestId, String orderedSub, String orderId) {
    QueuedProductOrderStatus current = getStatus(requestId, orderedSub).orElseThrow();
    if ("SUCCEEDED".equals(current.status())) {
      if (!orderId.equals(current.orderId()))
        throw OrderCustomException.operationFailed("이미 다른 주문으로 처리된 접수입니다.");
      return;
    }
    updateResult(requestId, orderedSub, "SUCCEEDED", "orderId", orderId);
  }

  @Override
  public void failed(String requestId, String orderedSub, String errorCode) {
    updateResult(requestId, orderedSub, "FAILED", "errorCode", errorCode);
  }

  private void updateResult(
      String requestId, String orderedSub, String next, String field, String value) {
    ddb.updateItem(
        UpdateItemRequest.builder()
            .tableName(table)
            .key(Map.of("requestId", s(requestId)))
            .conditionExpression("orderedSub = :sub AND #status <> :success")
            .updateExpression("SET #status = :next, #result = :value")
            .expressionAttributeNames(Map.of("#status", "status", "#result", field))
            .expressionAttributeValues(
                Map.of(
                    ":sub",
                    s(orderedSub),
                    ":next",
                    s(next),
                    ":success",
                    s("SUCCEEDED"),
                    ":value",
                    s(value)))
            .build());
  }

  private Map<String, AttributeValue> read(String requestId) {
    return ddb.getItem(
            GetItemRequest.builder()
                .tableName(table)
                .key(Map.of("requestId", s(requestId)))
                .consistentRead(true)
                .build())
        .item();
  }

  private static QueuedProductOrderStatus status(Map<String, AttributeValue> item) {
    return new QueuedProductOrderStatus(
        value(item, "requestId"),
        value(item, "status"),
        value(item, "orderId"),
        value(item, "errorCode"));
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

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
