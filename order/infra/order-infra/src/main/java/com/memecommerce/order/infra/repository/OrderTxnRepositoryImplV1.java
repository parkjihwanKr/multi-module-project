package com.memecommerce.order.infra.repository;

import static com.memecommerce.order.infra.constants.OrderTxnConstants.*;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import com.memecommerce.order.port.usecase.txn.result.PrepareTxnResult;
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

@Deprecated
@RequiredArgsConstructor
public class OrderTxnRepositoryImplV1 implements OrderTxnRepositoryV1 {

  private final DynamoDbClient dynamoDb;
  private final Clock clock;

  private final String orderTable;
  private final String prepareOutboxTable;

  // PREPARE (Order + Outbox 전용으로 축소)
  @Override
  public PrepareTxnResult prepare(DraftPrepareCommand cmd) {
    Instant now = Instant.now(clock);

    boolean overwrite = cmd.isOverwrite();

    try {
      if (overwrite) {
        // (1) 이전 PREPARE 주문을 CANCELLED로 마킹 (Order 내부 상태만)
        Update cancelOld = Update.builder()
            .tableName(orderTable)
            .key(Map.of(ID, s(cmd.getPrevOrderId())))
            .updateExpression("SET #st = :cancel, #updatedAt = :now")
            .conditionExpression("attribute_exists(#id) AND #st = :prepare")
            .expressionAttributeNames(Map.of(
                "#id", ID,
                "#st", STATUS,
                "#updatedAt", UPDATED_AT))
            .expressionAttributeValues(Map.of(
                ":prepare", s("PREPARE"),
                ":cancel", s("CANCELLED"),
                ":now", n(now.toEpochMilli())))
            .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
            .build();

        // (2) 새 PREPARE 주문 Put (멱등: attribute_not_exists)
        Put putNew = Put.builder()
            .tableName(orderTable)
            .item(orderItemForPrepare(cmd, now))
            .conditionExpression("attribute_not_exists(#pk)")
            .expressionAttributeNames(Map.of("#pk", ID))
            .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
            .build();

        dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder().update(cancelOld).build(),
                TransactWriteItem.builder().put(putNew).build())
            .build());

        return PrepareTxnResult.of(
            cmd.getCurrentOrderId(),
            cmd.getIdempotencyKey(),
            /*expiresAt*/ null,
            /*duplicated*/ true
        );
      }

      // overwrite 아님: NEW or REUSE
      // - NEW: Put 조건 성공
      // - REUSE: Put 조건 실패하면 Update로 recipient/memo 갱신 (idempotency 일치 조건)
      Put put = Put.builder()
          .tableName(orderTable)
          .item(orderItemForPrepare(cmd, now))
          .conditionExpression("attribute_not_exists(#pk)")
          .expressionAttributeNames(Map.of("#pk", ID))
          .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
          .build();

      try {
        dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
            .transactItems(TransactWriteItem.builder().put(put).build())
            .build());

        return PrepareTxnResult.of(
            cmd.getCurrentOrderId(),
            cmd.getIdempotencyKey(),
            /*expiresAt*/ null,
            /*duplicated*/ false
        );

      } catch (TransactionCanceledException putFail) {
        // REUSE: 기존 order가 존재한다면 recipient 갱신만 (조건: PREPARE + idem 동일)
        Update reuseUpdate = Update.builder()
            .tableName(orderTable)
            .key(Map.of(ID, s(cmd.getCurrentOrderId())))
            .updateExpression("SET #rn=:rn, #rp=:rp, #ra=:ra, #sm=:sm, #updatedAt=:now")
            .conditionExpression("attribute_exists(#id) AND #st=:prepare AND #idem=:idem")
            .expressionAttributeNames(Map.of(
                "#id", ID,
                "#st", STATUS,
                "#idem", IDEM,
                "#rn", RECIPIENT_NAME,
                "#rp", RECIPIENT_PHONE,
                "#ra", RECIPIENT_ADDRESS,
                "#sm", SHIPPING_MEMO,
                "#updatedAt", UPDATED_AT))
            .expressionAttributeValues(Map.of(
                ":prepare", s("PREPARE"),
                ":idem", s(cmd.getIdempotencyKey()),
                ":rn", s(cmd.getRecipientName()),
                ":rp", s(cmd.getRecipientPhoneNumber()),
                ":ra", s(cmd.getRecipientAddress()),
                ":sm", s(cmd.getShippingMemo() == null ? "" : cmd.getShippingMemo()),
                ":now", n(now.toEpochMilli())))
            .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
            .build();

        dynamoDb.updateItem(r -> r.tableName(orderTable).key(Map.of(ID, s(cmd.getCurrentOrderId())))
            .updateExpression(reuseUpdate.updateExpression())
            .conditionExpression(reuseUpdate.conditionExpression())
            .expressionAttributeNames(reuseUpdate.expressionAttributeNames())
            .expressionAttributeValues(reuseUpdate.expressionAttributeValues())
        );

        return PrepareTxnResult.of(
            cmd.getCurrentOrderId(),
            cmd.getIdempotencyKey(),
            /*expiresAt*/ null,
            /*duplicated*/ true
        );
      }

    } catch (TransactionCanceledException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  // outbox: prepare compensation / async effects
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
      // 멱등: 이미 있으면 OK 처리(중복 put)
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

  // ===== item builders =====
  private Map<String, AttributeValue> orderItemForPrepare(DraftPrepareCommand cmd, Instant now) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put(ID, s(cmd.getCurrentOrderId()));
    m.put(IDEM, s(cmd.getIdempotencyKey()));
    m.put(STATUS, s("PREPARE"));

    // OrderDraftPrepareCommand 변경으로 인해 여기서 채움 가능
    m.put(PRODUCT_ID, s(cmd.getProductId()));
    m.put(ORDERED_SUB, s(cmd.getOrderedSub()));
    m.put(QTY, n(cmd.getQuantity()));

    m.put(RECIPIENT_NAME, s(cmd.getRecipientName()));
    m.put(RECIPIENT_PHONE, s(cmd.getRecipientPhoneNumber()));
    m.put(RECIPIENT_ADDRESS, s(cmd.getRecipientAddress()));
    m.put(SHIPPING_MEMO, s(cmd.getShippingMemo() == null ? "" : cmd.getShippingMemo()));

    m.put(CREATED_AT, n(now.toEpochMilli()));
    m.put(UPDATED_AT, n(now.toEpochMilli()));
    m.put(IS_DELETED, AttributeValue.builder().bool(false).build());
    return m;
  }

  private Map<String, AttributeValue> prepareOutboxItem(PrepareOutboxCommand c, Instant now) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put("id", s(c.getOutboxId()));           // 멱등 키
    m.put("idempotencyKey", s(c.getIdempotencyKey()));
    m.put("type", s(c.getType()));             // 예: "PREPARE_COMPENSATE"
    m.put("status", s("REQUESTED"));
    m.put("payload", s(c.getPayloadJson()));   // JSON 문자열
    m.put("createdAt", n(now.toEpochMilli()));
    m.put("updatedAt", n(now.toEpochMilli()));
    return m;
  }

  private static AttributeValue s(String v) { return AttributeValue.builder().s(v).build(); }
  private static AttributeValue n(long v) { return AttributeValue.builder().n(Long.toString(v)).build(); }
}
