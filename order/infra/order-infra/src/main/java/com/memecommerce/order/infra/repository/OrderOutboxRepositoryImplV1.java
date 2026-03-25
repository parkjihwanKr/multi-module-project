package com.memecommerce.order.infra.repository;

import com.memecommerce.order.port.repository.OrderOutboxRepositoryV1;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

@RequiredArgsConstructor
public class OrderOutboxRepositoryImplV1 implements OrderOutboxRepositoryV1 {

  private final DynamoDbClient dynamoDb;
  private final Clock clock;

  private final String prepareOutboxTable;

  @Override
  public void putPrepareOutboxRequested(PrepareOutboxCommand c) {
    Instant now = Instant.now(clock);

    Put put = Put.builder()
        .tableName(prepareOutboxTable)
        .item(prepareOutboxItem(c, now))
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", "id"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());
    } catch (TransactionCanceledException e) {
      // 멱등: 이미 있으면 OK
    }
  }

  @Override
  public void markOutboxPublished(String outboxId) {
    Instant now = Instant.now(clock);

    Update upd = Update.builder()
        .tableName(prepareOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:pub, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id) AND #st=:req")
        .expressionAttributeNames(Map.of("#id", "id", "#st", "status", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":req", s("REQUESTED"),
            ":pub", s("PUBLISHED"),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
        .transactItems(TransactWriteItem.builder().update(upd).build())
        .build());
  }

  @Override
  public void markOutboxDone(String outboxId) {
    Instant now = Instant.now(clock);

    Update upd = Update.builder()
        .tableName(prepareOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:done, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id) AND (#st=:pub OR #st=:req)")
        .expressionAttributeNames(Map.of("#id", "id", "#st", "status", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":req", s("REQUESTED"),
            ":pub", s("PUBLISHED"),
            ":done", s("DONE"),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
        .transactItems(TransactWriteItem.builder().update(upd).build())
        .build());
  }

  private Map<String, AttributeValue> prepareOutboxItem(PrepareOutboxCommand c, Instant now) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put("id", s(c.getOutboxId()));            // 멱등 키
    m.put("orderId", s(c.getOrderId()));
    m.put("type", s(c.getType()));             // 예: "PREPARE_COMPENSATE"
    m.put("status", s("PENDING"));
    m.put("payload", s(c.getPayloadJson()));   // JSON 문자열
    m.put("createdAt", n(now.toEpochMilli()));
    m.put("updatedAt", n(now.toEpochMilli()));
    return m;
  }

  private static AttributeValue s(String v) { return AttributeValue.builder().s(v).build(); }
  private static AttributeValue n(long v) { return AttributeValue.builder().n(Long.toString(v)).build(); }
}
