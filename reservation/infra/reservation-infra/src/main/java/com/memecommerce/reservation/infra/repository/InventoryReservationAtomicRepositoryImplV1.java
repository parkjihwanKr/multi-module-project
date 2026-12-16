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
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class InventoryReservationAtomicRepositoryImplV1
    implements InventoryReservationAtomicRepositoryV1 {
  private final String inventoryReservationTable;
  private final DynamoDbClient dynamoDbClient;

  public InventoryReservationAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String inventoryReservationTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.inventoryReservationTable = inventoryReservationTable;
  }

  @Override
  public void putIfAbsent(InventoryReservation reservation) {
    validateReservationRequired(reservation);

    PutItemRequest req =
        PutItemRequest.builder()
            .tableName(inventoryReservationTable)
            .item(toItemMap(reservation))
            .conditionExpression("attribute_not_exists(#pk)")
            .expressionAttributeNames(Map.of("#pk", ORDER_ID))
            .build();

    try {
      dynamoDbClient.putItem(req);
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public void hold(InventoryReservation reservation) {
    validateReservationRequired(reservation);

    PutItemRequest req =
        PutItemRequest.builder()
            .tableName(inventoryReservationTable)
            .item(toItemMap(reservation))
            .conditionExpression("attribute_not_exists(#pk)")
            .expressionAttributeNames(Map.of("#pk", ORDER_ID))
            .build();

    try {
      dynamoDbClient.putItem(req);
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public InventoryReservation update(InventoryReservation reservation) {
    validateReservationRequired(reservation);

    PutItemRequest req =
        PutItemRequest.builder()
            .tableName(inventoryReservationTable)
            .item(toItemMap(reservation))
            .conditionExpression("attribute_exists(#pk)")
            .expressionAttributeNames(Map.of("#pk", ORDER_ID))
            .build();

    try {
      dynamoDbClient.putItem(req);
      return reservation;
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public void overwriteHeldByIdem(
      InventoryReservation reservation, Long expectedVer, String expectedIdempotencyKey) {

    validateReservationRequired(reservation);

    if (expectedVer == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "expectedVer");
    }
    if (expectedIdempotencyKey == null || expectedIdempotencyKey.isBlank()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "expectedIdempotencyKey");
    }

    PutItemRequest req =
        PutItemRequest.builder()
            .tableName(inventoryReservationTable)
            .item(toItemMap(reservation))
            .conditionExpression("attribute_exists(#pk) AND #ver = :v AND #idem = :k")
            .expressionAttributeNames(
                Map.of(
                    "#pk", ORDER_ID,
                    "#ver", VER,
                    "#idem", IDEMPOTENCY_KEY))
            .expressionAttributeValues(
                Map.of(
                    ":v", AttributeValue.builder().n(String.valueOf(expectedVer)).build(),
                    ":k", AttributeValue.builder().s(expectedIdempotencyKey).build()))
            .build();

    try {
      dynamoDbClient.putItem(req);
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.IDEMPOTENCY_MISMATCH);
    }
  }

  @Override
  public InventoryReservation consume(InventoryReservation partial) {
    validateReservationRequired(partial);

    if (partial.getStatus() == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "status");
    }
    if (partial.getUpdatedAt() == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "updatedAt");
    }

    Map<String, String> names = new HashMap<>();
    names.put("#pk", ORDER_ID);
    names.put("#status", STATUS);
    names.put("#updatedAt", UPDATED_AT);
    names.put("#releasedAt", RELEASED_AT);
    names.put("#ver", VER);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":held", s(InventoryReservationStatus.HELD.getCode()));
    values.put(":newStatus", s(partial.getStatus().getCode()));
    values.put(":updatedAt", n(partial.getUpdatedAt().toEpochMilli()));
    values.put(":inc", n(1L));

    StringBuilder updateExpr =
        new StringBuilder("SET #status = :newStatus, #updatedAt = :updatedAt ADD #ver :inc");

    if (partial.getReleasedAt() != null) {
      values.put(":releasedAt", n(partial.getReleasedAt().toEpochMilli()));
      updateExpr =
          new StringBuilder(
              "SET #status = :newStatus, #updatedAt = :updatedAt, #releasedAt = :releasedAt ADD #ver :inc");
    }

    UpdateItemRequest req =
        UpdateItemRequest.builder()
            .tableName(inventoryReservationTable)
            .key(Map.of(ORDER_ID, s(partial.getOrderId())))
            .updateExpression(updateExpr.toString())
            .conditionExpression("attribute_exists(#pk) AND #status = :held")
            .expressionAttributeNames(names)
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(req);
      return mapToInventoryReservation(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public InventoryReservation release(
      InventoryReservation updated, String expectedIdempotencyKey) {

    validateReservationRequired(updated);

    if (expectedIdempotencyKey == null || expectedIdempotencyKey.isBlank()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "idempotencyKey");
    }
    if (updated.getStatus() == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "status");
    }
    if (updated.getUpdatedAt() == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "updatedAt");
    }

    String heldCode = InventoryReservationStatus.HELD.getCode();

    Map<String, String> names = new HashMap<>();
    names.put("#pk", ORDER_ID);
    names.put("#s", STATUS);
    names.put("#ik", IDEMPOTENCY_KEY);
    names.put("#u", UPDATED_AT);
    names.put("#r", RELEASED_AT);
    names.put("#v", VER);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":held", s(heldCode));
    values.put(":k", s(expectedIdempotencyKey));
    values.put(":inc", n(1L));
    values.put(":newStatus", s(updated.getStatus().getCode()));
    values.put(":now", n(updated.getUpdatedAt().toEpochMilli()));
    values.put(":releasedAt", n(updated.getUpdatedAt().toEpochMilli()));

    UpdateItemRequest req =
        UpdateItemRequest.builder()
            .tableName(inventoryReservationTable)
            .key(Map.of(ORDER_ID, s(updated.getOrderId())))
            .updateExpression(
                "SET #s = :newStatus, #u = :now, #r = :releasedAt, #ik = :k ADD #v :inc")
            .conditionExpression(
                "attribute_exists(#pk) AND #s = :held AND (attribute_not_exists(#ik) OR #ik = :k)")
            .expressionAttributeNames(names)
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.NONE)
            .build();

    try {
      dynamoDbClient.updateItem(req);
      return updated;
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.IDEMPOTENCY_MISMATCH);
    }
  }

  private void validateReservationRequired(InventoryReservation reservation) {
    if (reservation == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "reservation");
    }
    if (reservation.getOrderId() == null || reservation.getOrderId().isBlank()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "orderId");
    }
  }

  private InventoryReservation mapToInventoryReservation(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_FOUND);
    }

    return InventoryReservation.builder()
        .orderId(getS(attrs, ORDER_ID))
        .productId(getS(attrs, PRODUCT_ID))
        .quantity(getNLong(attrs, QUANTITY))
        .status(getStatus(attrs, STATUS))
        .orderedSub(getS(attrs, ORDERED_SUB))
        .idempotencyKey(getS(attrs, IDEMPOTENCY_KEY))
        .createdAt(getInstantEpochMillis(attrs, CREATED_AT))
        .updatedAt(getInstantEpochMillis(attrs, UPDATED_AT))
        .expiresAt(getInstantEpochMillis(attrs, attrs.containsKey(EXPIRES_AT) ? EXPIRES_AT : "orderExpiresAt"))
        .releasedAt(getInstantEpochMillis(attrs, RELEASED_AT))
        .ttl(getNLong(attrs, TTL))
        .ver(getNLong(attrs, VER))
        .build();
  }

  private static InventoryReservationStatus getStatus(
      Map<String, AttributeValue> attrs, String key) {
    String code = getS(attrs, key);
    if (code == null || code.isBlank()) {
      return null;
    }
    return InventoryReservationStatus.from(code);
  }

  private static Instant getInstantEpochMillis(Map<String, AttributeValue> attrs, String key) {
    Long epoch = getNLong(attrs, key);
    return epoch == null ? null : Instant.ofEpochMilli(epoch);
  }

  private static String getS(Map<String, AttributeValue> attrs, String key) {
    AttributeValue value = attrs.get(key);
    return value == null ? null : value.s();
  }

  private static Long getNLong(Map<String, AttributeValue> attrs, String key) {
    AttributeValue value = attrs.get(key);
    if (value == null || value.n() == null) {
      return null;
    }
    return Long.parseLong(value.n());
  }

  private static Map<String, AttributeValue> toItemMap(InventoryReservation r) {
    Map<String, AttributeValue> m = new HashMap<>();

    m.put(ORDER_ID, s(r.getOrderId()));
    putS(m, PRODUCT_ID, r.getProductId());
    putN(m, QUANTITY, r.getQuantity());

    if (r.getStatus() != null) {
      m.put(STATUS, s(r.getStatus().getCode()));
    }

    putS(m, ORDERED_SUB, r.getOrderedSub());
    putS(m, IDEMPOTENCY_KEY, r.getIdempotencyKey());
    putEpochMillis(m, CREATED_AT, r.getCreatedAt());
    putEpochMillis(m, UPDATED_AT, r.getUpdatedAt());
    putEpochMillis(m, EXPIRES_AT, r.getExpiresAt());
    putEpochMillis(m, RELEASED_AT, r.getReleasedAt());
    putN(m, TTL, r.getTtl());
    putN(m, VER, r.getVer());

    return m;
  }

  private static AttributeValue s(String v) {
    return AttributeValue.builder().s(v).build();
  }

  private static AttributeValue n(long v) {
    return AttributeValue.builder().n(Long.toString(v)).build();
  }

  private static void putS(Map<String, AttributeValue> m, String key, String v) {
    if (v == null || v.isBlank()) {
      return;
    }
    m.put(key, s(v));
  }

  private static void putN(Map<String, AttributeValue> m, String key, Long v) {
    if (v == null) {
      return;
    }
    m.put(key, n(v));
  }

  private static void putEpochMillis(Map<String, AttributeValue> m, String key, Instant t) {
    if (t == null) {
      return;
    }
    m.put(key, n(t.toEpochMilli()));
  }
}
