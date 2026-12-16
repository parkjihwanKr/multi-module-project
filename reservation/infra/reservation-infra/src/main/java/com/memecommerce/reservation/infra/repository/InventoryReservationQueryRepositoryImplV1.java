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
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

public class InventoryReservationQueryRepositoryImplV1
    implements InventoryReservationQueryRepositoryV1 {
  private final String inventoryReservationTable;
  private final DynamoDbClient dynamoDbClient;

  public InventoryReservationQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String tableName) {
    this.dynamoDbClient = dynamoDbClient;
    this.inventoryReservationTable = tableName;
  }

  @Override
  public Optional<InventoryReservation> find(String orderId) {
    validateOrderId(orderId);
    return findItem(orderId);
  }

  @Override
  public Optional<InventoryReservation> findById(String orderId) {
    validateOrderId(orderId);
    return findItem(orderId);
  }

  @Override
  public Instant getTtl(String productId, String orderId) {
    validateOrderId(orderId);

    return findItem(orderId)
        .map(InventoryReservation::getTtl)
        .map(Instant::ofEpochSecond)
        .orElse(null);
  }

  @Override
  public List<InventoryReservation> findExpiredHeld(Instant now, int limit) {
    return independentReservations(dynamoDbClient.query(expiredHeldQuery(now, limit)).items());
  }

  @Override
  public Iterable<List<InventoryReservation>> getExpiredIndependentReservationPages(
      Instant now, int pageSize) {
    QueryRequest query = expiredHeldQuery(now, pageSize);
    // 1) 다음 페이지 키는 infra 안에서 처리하고 AWS 타입을 포트에 노출하지 않는다.
    return () -> dynamoDbClient.queryPaginator(query).stream()
        .map(page -> independentReservations(page.items()))
        .iterator();
  }

  private QueryRequest expiredHeldQuery(Instant now, int limit) {
    if (now == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "now");
    }
    if (limit <= 0) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "limit");
    }

    return QueryRequest.builder()
        .tableName(inventoryReservationTable)
        .indexName("StatusExpiresAtIndex")
        .keyConditionExpression("#status = :held AND #expiresAt <= :now")
        .expressionAttributeNames(Map.of("#status", STATUS, "#expiresAt", EXPIRES_AT))
        .expressionAttributeValues(
            Map.of(
                ":held", AttributeValue.fromS(InventoryReservationStatus.HELD.getCode()),
                ":now", AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
        .limit(limit)
        .build();
  }

  private List<InventoryReservation> independentReservations(
      List<Map<String, AttributeValue>> items) {
    return items.stream()
        .filter(item -> !item.containsKey("parentOrderId"))
        .map(this::toDomain)
        .toList();
  }

  private Optional<InventoryReservation> findItem(String orderId) {
    GetItemResponse response =
        dynamoDbClient.getItem(
            GetItemRequest.builder()
                .tableName(inventoryReservationTable)
                .key(Map.of(ORDER_ID, AttributeValue.fromS(orderId)))
                .consistentRead(true)
                .build());

    if (response == null || !response.hasItem() || response.item().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(toDomain(response.item()));
  }

  private InventoryReservation toDomain(Map<String, AttributeValue> attrs) {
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
    Long epochMillis = getNLong(attrs, key);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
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

  private void validateOrderId(String orderId) {
    if (orderId == null || orderId.isBlank()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "orderId");
    }
  }
}
