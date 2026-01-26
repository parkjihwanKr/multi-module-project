package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.entity.CancelReason;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderOutboxConstants;
import com.memecommerce.order.infra.constants.OrderTxnConstants;
import com.memecommerce.order.infra.outbox.OrderOutbox;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import java.math.BigDecimal;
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
public class OrderTxnRepositoryImplV2 implements OrderTxnRepositoryV2 {

  private final DynamoDbClient dynamoDb;
  private final Clock clock;

  private final String orderTable;
  private final String orderOutboxTable;

  /**
   * NEW: 신규 PREPARE Put만 수행 (조건: attribute_not_exists(pk))
   */
  @Override
  public void prepareNew(DraftPrepareCommand cmd) {
    Instant now = Instant.now(clock);

    Put put = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(cmd, now))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", OrderTxnConstants.ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());
    } catch (TransactionCanceledException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  /**
   * REUSE: 기존 PREPARE 주문 recipient/memo 갱신만 수행
   * - 조건: attribute_exists(id) AND status=PREPARE AND idempotencyKey 일치
   */
  @Override
  public void prepareReuse(DraftPrepareCommand cmd) {
    Instant now = Instant.now(clock);

    Update reuseUpdate = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderTxnConstants.ID, s(cmd.getCurrentOrderId())))
        .updateExpression("SET #rn=:rn, #rp=:rp, #ra=:ra, #sm=:sm, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id) AND #st=:prepare AND #idem=:idem")
        .expressionAttributeNames(Map.of(
            "#id", OrderTxnConstants.ID,
            "#st", OrderTxnConstants.STATUS,
            "#idem", OrderTxnConstants.IDEM,
            "#rn", OrderTxnConstants.RECIPIENT_NAME,
            "#rp", OrderTxnConstants.RECIPIENT_PHONE,
            "#ra", OrderTxnConstants.RECIPIENT_ADDRESS,
            "#sm", OrderTxnConstants.SHIPPING_MEMO,
            "#updatedAt", OrderTxnConstants.UPDATED_AT))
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

    try {
      // 단일 Update면 transact까지는 굳이 필요 없지만, 현재 스타일 유지해도 무방
      dynamoDb.updateItem(r -> r.tableName(orderTable)
          .key(Map.of(OrderTxnConstants.ID, s(cmd.getCurrentOrderId())))
          .updateExpression(reuseUpdate.updateExpression())
          .conditionExpression(reuseUpdate.conditionExpression())
          .expressionAttributeNames(reuseUpdate.expressionAttributeNames())
          .expressionAttributeValues(reuseUpdate.expressionAttributeValues())
      );
    } catch (TransactionCanceledException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  /**
   * OVERWRITE: (1) prevOrderId를 CANCELLED로 마킹 + (2) 새 PREPARE Put 을 같은 트랜잭션으로 수행.
   * - 여기서 prevOrderId 비교/판단은 하지 않는다. (상위에서 이미 결정됨)
   */
  @Override
  public void prepareOverwrite(DraftPrepareCommand cmd) {
    Instant now = Instant.now(clock);

    Update cancelOld = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderTxnConstants.ID, s(cmd.getPrevOrderId())))
        .updateExpression("SET #st = :cancel, #updatedAt = :now")
        .conditionExpression("attribute_exists(#id) AND #st = :prepare")
        .expressionAttributeNames(Map.of(
            "#id", OrderTxnConstants.ID,
            "#st", OrderTxnConstants.STATUS,
            "#updatedAt", OrderTxnConstants.UPDATED_AT))
        .expressionAttributeValues(Map.of(
            ":prepare", s("PREPARE"),
            ":cancel", s("CANCELLED"),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    Put putNew = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(cmd, now))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", OrderTxnConstants.ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(cancelOld).build(),
              TransactWriteItem.builder().put(putNew).build())
          .build());
    } catch (TransactionCanceledException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public Order cancel(CancelTxnCommand cmd) {
    Instant now = Instant.now(clock);

    // 0) outbox id (멱등 키)
    String outboxId = OrderOutbox.cancelOutboxId(cmd.getId());

    // 1) Order Update 조건식: 존재 + 소유자 + (PREPARE 또는 (CANCELLED + idem 동일))
    String orderCond =
        "attribute_exists(#id) AND #orderedSub = :sub AND (" +
            "(#st = :prepare AND #idem = :idem) OR " +
            "(#st = :cancelled AND #idem = :idem)" +
            ")";

    String orderUpdate =
        "SET #st = :cancelled, #cancelReason = :reason, #cancelReasonCode = :reasonCode, " +
            "#cancelledAt = :now, #updatedAt = :now";

    Update updateOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderTxnConstants.ID, s(cmd.getId())))
        .updateExpression(orderUpdate)
        .conditionExpression(orderCond)
        .expressionAttributeNames(Map.of(
            "#id", OrderTxnConstants.ID,
            "#orderedSub", OrderTxnConstants.ORDERED_SUB,
            "#st", OrderTxnConstants.STATUS,
            "#idem", OrderTxnConstants.IDEM,
            "#updatedAt", OrderTxnConstants.UPDATED_AT,
            "#cancelledAt", OrderTxnConstants.CANCELLED_AT,
            "#cancelReason", OrderTxnConstants.CANCEL_REASON,
            "#cancelReasonCode", OrderTxnConstants.CANCEL_REASON_CODE
        ))
        .expressionAttributeValues(Map.of(
            ":sub", s(cmd.getOrderedSub()),
            ":prepare", s("PREPARE"),
            ":cancelled", s("CANCELLED"),
            ":idem", s(cmd.getIdempotencyKey()),
            ":reason", s(cmd.getReason()),
            ":reasonCode", s(cmd.getReasonCode() == null ? "" : cmd.getReasonCode()),
            ":now", n(now.toEpochMilli())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 2) Outbox Put (비동기 후속 작업 예약)
    Put putOutbox = Put.builder()
        .tableName(orderOutboxTable)
        .item(outboxItemForCancel(cmd, outboxId, now))
        // 멱등 보장: 동일 outboxId 중복 put 방지
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk",
            OrderOutboxConstants.OUTBOX_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) 원자 실행: Order 업데이트 + Outbox Put
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updateOrder).build(),
              TransactWriteItem.builder().put(putOutbox).build()
          )
          .build());

      // 4) 반환용 최신 Order 조회 (TransactWrite는 ALL_NEW 반환 불가)
      Map<String, AttributeValue> item = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderTxnConstants.ID, s(cmd.getId()))))
          .item();

      return mapToOrder(item);

    } catch (TransactionCanceledException e) {
      // 트랜잭션 실패 = (Order cond 실패) OR (Outbox 중복 put) OR 레이스
      // 1) 먼저 cancel 실패를 세분화하여 "진짜 실패"면 throw
      // 2) 단, "이미 처리된 멱등 성공"이라면 성공처럼 반환

      // (a) Order 현재 상태 조회
      Map<String, AttributeValue> orderItem = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderTxnConstants.ID, s(cmd.getId())))
              .projectionExpression("#st, #sub, #idem")
              .expressionAttributeNames(Map.of(
                  "#st", OrderTxnConstants.STATUS,
                  "#sub", OrderTxnConstants.ORDERED_SUB,
                  "#idem", OrderTxnConstants.IDEM
              )))
          .item();

      if (orderItem == null || orderItem.isEmpty()) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      String storedSub = getS(orderItem.get(OrderTxnConstants.ORDERED_SUB));
      String storedStatus = getS(orderItem.get(OrderTxnConstants.STATUS));
      String storedIdem = getS(orderItem.get(OrderTxnConstants.IDEM));

      if (storedSub != null && !storedSub.equals(cmd.getOrderedSub())) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
      }

      if (!"PREPARE".equals(storedStatus) && !"CANCELLED".equals(storedStatus)) {
        throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
      }

      if (storedIdem != null && !storedIdem.equals(cmd.getIdempotencyKey())) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      // 여기까지 왔다면 Order는 "이미 CANCELLED(같은 idem)"일 가능성이 큼
      // (b) Outbox가 이미 존재하면: 완전한 멱등 성공으로 간주하고 반환
      Map<String, AttributeValue> outboxItem = dynamoDb.getItem(g -> g
              .tableName(orderOutboxTable)
              .key(Map.of(
                  OrderOutboxConstants.OUTBOX_ID, s(outboxId)
              )))
          .item();

      if (outboxItem != null && !outboxItem.isEmpty()) {
        // 이미 처리된 상태(멱등 성공)
        Map<String, AttributeValue> fullOrder = dynamoDb.getItem(g -> g
                .tableName(orderTable)
                .key(Map.of(OrderTxnConstants.ID, s(cmd.getId()))))
            .item();
        return mapToOrder(fullOrder);
      }

      // Outbox가 없는데 트랜잭션이 실패했다면(레이스/일시 오류)
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);

    } catch (Exception ex) {
      throw ex;
    }
  }

  private Map<String, AttributeValue> orderItemForPrepare(DraftPrepareCommand cmd, Instant now) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put(OrderTxnConstants.ID, s(cmd.getCurrentOrderId()));
    m.put(OrderTxnConstants.IDEM, s(cmd.getIdempotencyKey()));
    m.put(OrderTxnConstants.STATUS, s("PREPARE"));

    m.put(OrderTxnConstants.PRODUCT_ID, s(cmd.getProductId()));
    m.put(OrderTxnConstants.ORDERED_SUB, s(cmd.getOrderedSub()));
    m.put(OrderTxnConstants.QTY, n(cmd.getQuantity()));

    m.put(OrderTxnConstants.RECIPIENT_NAME, s(cmd.getRecipientName()));
    m.put(OrderTxnConstants.RECIPIENT_PHONE, s(cmd.getRecipientPhoneNumber()));
    m.put(OrderTxnConstants.RECIPIENT_ADDRESS, s(cmd.getRecipientAddress()));
    m.put(OrderTxnConstants.SHIPPING_MEMO, s(cmd.getShippingMemo() == null ? "" : cmd.getShippingMemo()));

    m.put(OrderTxnConstants.CREATED_AT, n(now.toEpochMilli()));
    m.put(OrderTxnConstants.UPDATED_AT, n(now.toEpochMilli()));
    m.put(OrderTxnConstants.IS_DELETED, AttributeValue.builder().bool(false).build());
    return m;
  }

  private Map<String, AttributeValue> outboxItemForCancel(
      CancelTxnCommand cmd, String outboxId, Instant now) {

    Map<String, AttributeValue> m = new HashMap<>();

    m.put(OrderOutboxConstants.OUTBOX_ID, s(outboxId));
    m.put(OrderOutboxConstants.ORDER_ID, s(cmd.getId()));
    m.put(OrderOutboxConstants.PRODUCT_ID, s(cmd.getProductId()));
    m.put(OrderOutboxConstants.QTY, n(cmd.getQuantity()));
    m.put(OrderOutboxConstants.ORDERED_SUB, s(cmd.getOrderedSub()));

    m.put(OrderOutboxConstants.TYPE, s(OrderOutboxConstants.TYPE_INVENTORY_RELEASE));
    m.put(OrderOutboxConstants.STATUS, s(OrderOutboxConstants.STATUS_PENDING));

    m.put(OrderOutboxConstants.PAYLOAD, s(""));
    m.put(OrderOutboxConstants.CREATED_AT, n(now.toEpochMilli()));
    m.put(OrderOutboxConstants.UPDATED_AT, n(now.toEpochMilli()));
    m.put(OrderOutboxConstants.LAST_ERROR, s(""));

    return m;
  }

  @Override
  public void putPrepareOutboxRequested(PrepareOutboxCommand c) {
    Instant now = Instant.now(clock);

    Put put = Put.builder()
        .tableName(orderOutboxTable)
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
  public void markOutboxProcessing(String outboxId) {
    Instant now = Instant.now(clock);

    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:proc, #updatedAt=:now")
        // PENDING에서만 PROCESSING으로
        .conditionExpression("attribute_exists(#id) AND #st=:pending")
        .expressionAttributeNames(Map.of("#id", "id", "#st", "status", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":pending", s("PENDING"),
            ":proc", s("PROCESSING"),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());
    } catch (TransactionCanceledException ignore) {
      // 이미 PROCESSING/DONE이거나 레이스면 무시(멱등)
    }
  }

  @Override
  public void markOutboxDone(String outboxId) {
    Instant now = Instant.now(clock);

    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:done, #updatedAt=:now")
        // PROCESSING 또는 PENDING에서 DONE으로
        .conditionExpression("attribute_exists(#id) AND (#st=:proc OR #st=:pending)")
        .expressionAttributeNames(Map.of("#id", "id", "#st", "status", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":pending", s("PENDING"),
            ":proc", s("PROCESSING"),
            ":done", s("DONE"),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());
    } catch (TransactionCanceledException ignore) {
      // 멱등
    }
  }

  @Override
  public void markOutboxFailed(String outboxId, String lastError) {
    Instant now = Instant.now(clock);

    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of("id", s(outboxId)))
        .updateExpression("SET #st=:failed, #lastError=:err, #updatedAt=:now")
        .conditionExpression("attribute_exists(#id)")
        .expressionAttributeNames(Map.of(
            "#id", "id",
            "#st", "status",
            "#lastError", "lastError",
            "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":failed", s("FAILED"),
            ":err", s(lastError == null ? "" : lastError),
            ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());
    } catch (TransactionCanceledException ignore) {
      // 멱등
    }
  }

  private Map<String, AttributeValue> prepareOutboxItem(
      PrepareOutboxCommand c, Instant now) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put("id", s(c.getOutboxId()));            // 멱등 키
    m.put("orderId", s(c.getOrderId()));
    m.put("type", s(c.getType()));             // 예: "PREPARE_COMPENSATE"
    m.put("status", s("PENDING"));
    m.put("payload", s(c.getPayloadJson()));   // JSON 문자열
    m.put("createdAt", n(now.toEpochMilli()));
    m.put("updatedAt", n(now.toEpochMilli()));
    m.put("lastError", s(""));
    return m;
  }
  private static AttributeValue s(String v) { return AttributeValue.builder().s(v).build(); }
  private static AttributeValue n(long v) { return AttributeValue.builder().n(Long.toString(v)).build(); }
  private static String getS(AttributeValue av) {
    return av == null ? null : av.s();
  }
  private Order mapToOrder(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) return null;

    // cancelReason은 CANCEL_REASON(문자열) 우선, 없으면 CANCEL_REASON_CODE fallback
    String cancelReasonCode = readS(attrs, OrderTxnConstants.CANCEL_REASON);
    if (cancelReasonCode == null) cancelReasonCode = readS(attrs, OrderTxnConstants.CANCEL_REASON_CODE);

    return Order.Builder.builder()
        // 필수/기본 필드들 (TxnRepo가 실제로 다루는 것 중심)
        .id(readS(attrs, OrderTxnConstants.ID))
        .productId(readS(attrs, OrderTxnConstants.PRODUCT_ID))
        .quantity(readLong(attrs, OrderTxnConstants.QTY))
        .status(OrderStatus.from(readS(attrs,OrderTxnConstants.STATUS))) // unknown -> PREPARE 방어 :contentReference[oaicite:3]{index=3}

        .orderedSub(readS(attrs, OrderTxnConstants.ORDERED_SUB))
        .idempotencyKey(readS(attrs, OrderTxnConstants.IDEM))

        .recipientName(readS(attrs, OrderTxnConstants.RECIPIENT_NAME))
        .recipientPhoneNumber(readS(attrs, OrderTxnConstants.RECIPIENT_PHONE))
        .recipientAddress(readS(attrs, OrderTxnConstants.RECIPIENT_ADDRESS))
        // 저장 시 "" 넣는 곳이 있으니(prepare), blank면 null로 정규화
        .shippingMemo(readS(attrs, OrderTxnConstants.SHIPPING_MEMO))

        .createdAt(readInstantEpochMillis(attrs, OrderTxnConstants.CREATED_AT))
        .updatedAt(readInstantEpochMillis(attrs, OrderTxnConstants.UPDATED_AT))

        .cancelledAt(readInstantEpochMillis(attrs, OrderTxnConstants.CANCELLED_AT))
        .cancelReason(CancelReason.fromCode(cancelReasonCode)) // unknown -> OTHER 방어 :contentReference[oaicite:4]{index=4}
        .isDeleted(readBool(attrs, OrderTxnConstants.IS_DELETED))

        // 아래는 현재 TxnRepo에서는 세팅/업데이트 안 하는 필드들이라
        // "테이블에 존재하면 읽고, 없으면 null"로 둠 (유연하게 방어)
        .price(readBigDecimal(attrs, "price"))
        .totalPrice(readBigDecimal(attrs, "totalPrice"))
        .paidAt(readInstantEpochMillis(attrs, "paidAt"))
        .ver(readLong(attrs, "ver"))

        .productOwnerSub(readS(attrs, "productOwnerSub"))
        .productOwnerNickname(readS(attrs, "productOwnerNickname"))
        .productCoverImageKey(readS(attrs, "productCoverImageKey"))
        .productName(readS(attrs, "productName"))
        .productDescription(readS(attrs, "productDescription"))

        .paymentKey(readS(attrs, "paymentKey"))
        .paymentProvider(readS(attrs, "paymentProvider"))
        .paymentMethod(readS(attrs, "paymentMethod"))

        .build();
  }

  private static String readS(Map<String, AttributeValue> m, String key) {
    AttributeValue av = m.get(key);
    if (av == null) return null;
    String s = av.s();
    if (s == null) return null;
    s = s.trim();
    return s.isEmpty() ? null : s;
  }

  private static Long readLong(Map<String, AttributeValue> m, String key) {
    AttributeValue av = m.get(key);
    if (av == null) return null;

    String n = av.n();
    if (n != null && !n.isBlank()) return Long.parseLong(n);

    String s = av.s();
    if (s != null && !s.isBlank()) return Long.parseLong(s);

    return null;
  }

  private static Boolean readBool(Map<String, AttributeValue> m, String key) {
    AttributeValue av = m.get(key);
    if (av == null) return null;

    // DynamoDB native BOOL
    if (av.bool() != null) return av.bool();

    // 방어: "true"/"false" 문자열로 저장된 경우
    String s = av.s();
    if (s == null || s.isBlank()) return null;
    return Boolean.parseBoolean(s);
  }

  private static Instant readInstantEpochMillis(Map<String, AttributeValue> m, String key) {
    AttributeValue av = m.get(key);
    if (av == null) return null;

    String n = av.n();
    if (n != null && !n.isBlank()) {
      return Instant.ofEpochMilli(Long.parseLong(n));
    }

    // 방어: ISO 문자열로 저장된 경우
    String s = av.s();
    if (s != null && !s.isBlank()) {
      return Instant.parse(s);
    }

    return null;
  }

  private static BigDecimal readBigDecimal(Map<String, AttributeValue> m, String key) {
    AttributeValue av = m.get(key);
    if (av == null) return null;

    String n = av.n();
    if (n != null && !n.isBlank()) return new BigDecimal(n);

    String s = av.s();
    if (s != null && !s.isBlank()) return new BigDecimal(s);

    return null;
  }

  private RuntimeException classifyCancelFailure(CancelTxnCommand cmd) {
    Map<String, AttributeValue> item = dynamoDb.getItem(g -> g
            .tableName(orderTable)
            .key(Map.of(OrderTxnConstants.ID, s(cmd.getId())))
            .projectionExpression("#st, #sub, #idem")
            .expressionAttributeNames(Map.of(
                "#st", OrderTxnConstants.STATUS,
                "#sub", OrderTxnConstants.ORDERED_SUB,
                "#idem", OrderTxnConstants.IDEM
            )))
        .item();

    if (item == null || item.isEmpty())
      return new OrderCustomException(OrderExceptionCode.NOT_FOUND);

    String storedSub = getS(item.get(OrderTxnConstants.ORDERED_SUB));
    String storedStatus = getS(item.get(OrderTxnConstants.STATUS));
    String storedIdem = getS(item.get(OrderTxnConstants.IDEM));

    if (storedSub != null && !storedSub.equals(cmd.getOrderedSub()))
      return new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);

    if (!"PREPARE".equals(storedStatus) && !"CANCELLED".equals(storedStatus))
      return new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);

    if (storedIdem != null && !storedIdem.equals(cmd.getIdempotencyKey()))
      return new OrderCustomException(OrderExceptionCode.CONFLICT);

    return new OrderCustomException(OrderExceptionCode.CONFLICT);
  }
}
