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
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.infra.constants.InventoryReservationConstants;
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

public class InventoryReservationTxnRepositoryImplV1 implements InventoryReservationTxnRepositoryV1 {
  private final String inventoryReservationTable;
  private final DynamoDbClient dynamoDbClient;

  public InventoryReservationTxnRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String inventoryReservationTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.inventoryReservationTable = inventoryReservationTable;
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
