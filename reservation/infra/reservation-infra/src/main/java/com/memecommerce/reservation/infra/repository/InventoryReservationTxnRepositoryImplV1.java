package com.memecommerce.reservation.infra.repository;

import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.CREATED_AT;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.EXPIRES_AT;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.IDEMPOTENCY_KEY;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.ORDERED_SUB;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.ORDER_ID;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.PRODUCT_ID;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.QUANTITY;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.RELEASED_AT;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.STATUS;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.TTL;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.UPDATED_AT;
import static com.memecommerce.reservation.infra.constants.InventoryReservationConstants.VER;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.infra.constants.InventoryReservationConstants;
import com.memecommerce.reservation.infra.outbox.InventoryReservationOutbox;
import com.memecommerce.reservation.infra.outbox.InventoryReservationOutboxDdbConstants;
import com.memecommerce.reservation.infra.outbox.InventoryReservationOutboxItemMapper;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class InventoryReservationTxnRepositoryImplV1 implements InventoryReservationTxnRepositoryV1 {
  private final String inventoryReservationTable;
  private final String reservationOutboxTable;
  private final DynamoDbClient dynamoDbClient;

  public InventoryReservationTxnRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String inventoryReservationTable, String reservationOutboxTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.inventoryReservationTable = inventoryReservationTable;
    this.reservationOutboxTable = reservationOutboxTable;
  }

  @Override
  public void rehold(String prevId, InventoryReservation inventoryReservation) {

    if (prevId == null || prevId.isBlank())
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "prevId");

    if (inventoryReservation == null)
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "reservation");

    if (inventoryReservation.getOrderId() == null || inventoryReservation.getOrderId().isBlank())
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "orderId");

    if (inventoryReservation.getIdempotencyKey() == null
        || inventoryReservation.getIdempotencyKey().isBlank())
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "idempotencyKey");

    // 1) Delete(prev)
    Delete deletePrev = Delete.builder()
        .tableName(inventoryReservationTable)
        .key(Map.of(
            InventoryReservationConstants.ORDER_ID, AttributeValue.builder().s(prevId).build()
        ))
        .build();

    // 2) Put(new) item map (LOW-LEVEL로 직접 맵핑)
    Map<String, AttributeValue> item = toItemMap(inventoryReservation);

    Map<String, String> names = Map.of(
        "#pk", InventoryReservationConstants.ORDER_ID,
        "#ik", InventoryReservationConstants.IDEMPOTENCY_KEY
    );

    Map<String, AttributeValue> values = Map.of(
        ":idem", AttributeValue.builder().s(inventoryReservation.getIdempotencyKey()).build()
    );

    Put putNew = Put.builder()
        .tableName(inventoryReservationTable)
        .item(item)
        .conditionExpression("attribute_not_exists(#pk) OR #ik = :idem")
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().delete(deletePrev).build(),
                  TransactWriteItem.builder().put(putNew).build()
              )
              .build()
      );
    } catch (TransactionCanceledException e) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.TRANS_WRITE_CONFLICT);
    }
  }

  @Override
  public boolean expireAndReleaseInventory(InventoryReservation reservation, Instant now) {
    if (reservation == null || reservation.getOrderId() == null || reservation.getOrderId().isBlank()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "reservation.orderId");
    }
    if (now == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "now");
    }
    if (reservation.getProductId() == null || reservation.getProductId().isBlank()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "reservation.productId");
    }
    if (reservation.getQuantity() == null || reservation.getQuantity() <= 0) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "reservation.quantity");
    }
    Map<String, String> names = Map.of(
        "#pk", ORDER_ID,
        "#status", STATUS,
        "#expiresAt", EXPIRES_AT,
        "#updatedAt", UPDATED_AT,
        "#releasedAt", RELEASED_AT,
        "#parentOrderId", "parentOrderId",
        "#ttl", TTL,
        "#ver", VER);
    Map<String, AttributeValue> values = Map.of(
        ":held", s(InventoryReservationStatus.HELD.getCode()),
        ":expired", s(InventoryReservationStatus.EXPIRED.getCode()),
        ":now", n(now.toEpochMilli()),
        ":zero", n(0L),
        ":inc", n(1L));

    Update expireReservation = Update.builder()
        .tableName(inventoryReservationTable)
        .key(Map.of(ORDER_ID, s(reservation.getOrderId())))
        .updateExpression(
            "SET #status = :expired, #updatedAt = :now, #releasedAt = :now, #ttl = :zero ADD #ver :inc")
        .conditionExpression(
            "attribute_exists(#pk) AND attribute_not_exists(#parentOrderId) AND #status = :held AND #expiresAt <= :now")
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    String idempotencyKey = "EXPIRE#" + reservation.getOrderId();
    String outboxId = InventoryReservationOutboxDdbConstants.TYPE_RELEASE
        + InventoryReservationOutboxDdbConstants.ID_DELIMITER
        + reservation.getOrderId()
        + InventoryReservationOutboxDdbConstants.ID_DELIMITER
        + idempotencyKey;
    InventoryReservationOutbox outbox = InventoryReservationOutbox.of(
        outboxId,
        InventoryReservationOutboxDdbConstants.TYPE_RELEASE,
        InventoryReservationOutboxDdbConstants.STATUS_PENDING,
        reservation.getOrderId(),
        reservation.getProductId(),
        reservation.getOrderedSub(),
        idempotencyKey,
        reservation.getQuantity(),
        releasePayload(reservation, outboxId, idempotencyKey, now),
        now);
    Put putOutbox = Put.builder()
        .tableName(reservationOutboxTable)
        .item(InventoryReservationOutboxItemMapper.toItem(outbox))
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", "id"))
        .build();

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(expireReservation).build(),
                  TransactWriteItem.builder().put(putOutbox).build())
              .build());
      return true;
    } catch (TransactionCanceledException e) {
      // 1) 다른 실행이 이미 처리한 예약만 건너뛰고 일시 장애는 재시도한다.
      var reasons = e.cancellationReasons();
      if (reasons != null && !reasons.isEmpty()
          && reasons.stream().anyMatch(reason -> "ConditionalCheckFailed".equals(reason.code()))
          && reasons.stream().allMatch(reason -> reason.code() == null
              || "None".equals(reason.code()) || "ConditionalCheckFailed".equals(reason.code()))) {
        return false;
      }
      throw e;
    }
  }

  private static String releasePayload(
      InventoryReservation reservation, String outboxId, String idempotencyKey, Instant now) {
    return "{\"id\":\"" + outboxId
        + "\",\"type\":\"" + InventoryReservationOutboxDdbConstants.TYPE_RELEASE
        + "\",\"status\":\"" + InventoryReservationOutboxDdbConstants.STATUS_PENDING
        + "\",\"orderId\":\"" + reservation.getOrderId()
        + "\",\"productId\":\"" + reservation.getProductId()
        + "\",\"orderedSub\":\"" + reservation.getOrderedSub()
        + "\",\"idempotencyKey\":\"" + idempotencyKey
        + "\",\"qty\":" + reservation.getQuantity()
        + ",\"createdAt\":" + now.toEpochMilli() + "}";
  }

  /**
   * InventoryReservation 엔티티 -> DynamoDB Item(Map) 변환.
   * DynamoDbClient only 전제라 Enhanced TableSchema 없이 직접 맵핑한다.
   */
  private static Map<String, AttributeValue> toItemMap(InventoryReservation r) {
    Map<String, AttributeValue> m = new HashMap<>();

    // required
    m.put(ORDER_ID, s(r.getOrderId()));

    // optional
    putS(m, PRODUCT_ID, r.getProductId());
    putN(m, QUANTITY, r.getQuantity());

    if (r.getStatus() != null) {
      // status는 enum이면 code/string을 넣는 형태로 맞추기
      // (getCode()가 없으면 toString()으로 바꿔)
      m.put(STATUS, s(r.getStatus().getCode()));
    }

    putS(m, ORDERED_SUB, r.getOrderedSub());
    putS(m, IDEMPOTENCY_KEY, r.getIdempotencyKey());

    putEpochMillis(m, CREATED_AT, r.getCreatedAt());
    putEpochMillis(m, UPDATED_AT, r.getUpdatedAt());
    putEpochMillis(m, EXPIRES_AT, r.getExpiresAt());
    putEpochMillis(m, RELEASED_AT, r.getReleasedAt());

    // ttl은 seconds(long) 저장이면 그대로 N으로
    putN(m, TTL, r.getTtl());

    putN(m, VER, r.getVer());

    return m;
  }

  // ======= small helpers =======
  private static AttributeValue s(String v) {
    return AttributeValue.builder().s(v).build();
  }

  private static AttributeValue n(long v) {
    return AttributeValue.builder().n(Long.toString(v)).build();
  }

  private static void putS(Map<String, AttributeValue> m, String key, String v) {
    if (v == null || v.isBlank()) return;
    m.put(key, s(v));
  }

  private static void putN(Map<String, AttributeValue> m, String key, Long v) {
    if (v == null) return;
    m.put(key, n(v));
  }

  private static void putEpochMillis(Map<String, AttributeValue> m, String key, Instant t) {
    if (t == null) return;
    m.put(key, n(t.toEpochMilli()));
  }
}
