package com.memecommerce.reservation.infra.export.repository;

import static com.memecommerce.reservation.infra.export.constants.ReservationDdbExpressions.CONDITION_HELD;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbExpressions.ORDER_ID_NOT_EXISTS;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbExpressions.UPDATE_RELEASE;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_CREATED_AT;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_EXPIRES_AT;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_IDEMPOTENCY_KEY;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_ORDERED_SUB;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_ORDER_ID;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_PRODUCT_ID;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_QUANTITY;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_RELEASED_AT;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_STATUS;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_TTL;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_UPDATED_AT;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_VER;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_ORDER_ID;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_RELEASED_AT;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_STATUS;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_UPDATED_AT;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_VER;
import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.infra.export.validator.ReservationOutboundValidator;
import com.memecommerce.reservation.port.export.usecase.command.HoldReservationCommand;
import com.memecommerce.reservation.port.export.usecase.command.ReleaseReservationCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class ReservationCommandOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ReservationOutboundValidator validator;

  public ReservationCommandOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      ReservationOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public InventoryReservation hold(HoldReservationCommand command, Instant now) {
    validator.validateHold(command, now);
    InventoryReservation reservation = toHeldReservation(command, now);
    try {
      dynamoDbClient.putItem(PutItemRequest.builder()
          .tableName(table)
          .item(toItem(reservation))
          .conditionExpression(ORDER_ID_NOT_EXISTS)
          .expressionAttributeNames(Map.of(NAME_ORDER_ID, FIELD_ORDER_ID))
          .build());
      return reservation;
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryReservationCustomException(InventoryReservationExceptionCode.ALREADY_EXISTS);
    }
  }

  public InventoryReservation release(ReleaseReservationCommand command, Instant now) {
    validator.validateRelease(command, now);
    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(UpdateItemRequest.builder()
          .tableName(table)
          .key(Map.of(FIELD_ORDER_ID, s(command.getOrderId())))
          .updateExpression(UPDATE_RELEASE)
          .conditionExpression(CONDITION_HELD)
          .expressionAttributeNames(Map.of(
              NAME_ORDER_ID, FIELD_ORDER_ID, NAME_STATUS, FIELD_STATUS,
              NAME_UPDATED_AT, FIELD_UPDATED_AT, NAME_RELEASED_AT, FIELD_RELEASED_AT,
              NAME_VER, FIELD_VER))
          .expressionAttributeValues(Map.of(
              ":held", s(InventoryReservationStatus.HELD.getCode()),
              ":released", s(InventoryReservationStatus.RELEASED.getCode()),
              ":now", n(now.toEpochMilli()), ":one", n(1L)))
          .returnValues(ReturnValue.ALL_NEW)
          .build());
      return toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_HELD_STATUS);
    }
  }

  private static InventoryReservation toHeldReservation(HoldReservationCommand command, Instant now) {
    Instant expiresAt = now.plus(command.getTtl());
    return InventoryReservation.builder()
        .orderId(command.getCurrentOrderId())
        .productId(command.getProductId())
        .quantity(command.getReserveQty())
        .status(InventoryReservationStatus.HELD)
        .createdAt(now)
        .updatedAt(now)
        .expiresAt(expiresAt)
        .ttl(expiresAt.getEpochSecond())
        .ver(1L)
        .orderedSub(command.getOrderedSub())
        .idempotencyKey(command.getIdempotencyKey())
        .build();
  }

  static InventoryReservation toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) {
      throw new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_FOUND);
    }
    return InventoryReservation.builder()
        .orderId(stringValue(item, FIELD_ORDER_ID))
        .productId(stringValue(item, FIELD_PRODUCT_ID))
        .quantity(longValue(item, FIELD_QUANTITY))
        .status(InventoryReservationStatus.from(stringValue(item, FIELD_STATUS)))
        .createdAt(instantValue(item, FIELD_CREATED_AT))
        .updatedAt(instantValue(item, FIELD_UPDATED_AT))
        .expiresAt(instantValue(item, item.containsKey(FIELD_EXPIRES_AT) ? FIELD_EXPIRES_AT : "orderExpiresAt"))
        .releasedAt(instantValue(item, FIELD_RELEASED_AT))
        .ttl(longValue(item, FIELD_TTL))
        .ver(longValue(item, FIELD_VER))
        .orderedSub(stringValue(item, FIELD_ORDERED_SUB))
        .idempotencyKey(stringValue(item, FIELD_IDEMPOTENCY_KEY))
        .build();
  }

  private static Map<String, AttributeValue> toItem(InventoryReservation reservation) {
    return Map.ofEntries(
        Map.entry(FIELD_ORDER_ID, s(reservation.getOrderId())),
        Map.entry(FIELD_PRODUCT_ID, s(reservation.getInventoryId())),
        Map.entry("baseProductId", s(reservation.getBaseProductId())),
        Map.entry(FIELD_QUANTITY, n(reservation.getQuantity())),
        Map.entry(FIELD_STATUS, s(reservation.getStatus().getCode())),
        Map.entry(FIELD_CREATED_AT, n(reservation.getCreatedAt().toEpochMilli())),
        Map.entry(FIELD_UPDATED_AT, n(reservation.getUpdatedAt().toEpochMilli())),
        Map.entry(FIELD_EXPIRES_AT, n(reservation.getExpiresAt().toEpochMilli())),
        Map.entry(FIELD_TTL, n(reservation.getTtl())),
        Map.entry(FIELD_VER, n(reservation.getVer())),
        Map.entry(FIELD_ORDERED_SUB, s(reservation.getOrderedSub())),
        Map.entry(FIELD_IDEMPOTENCY_KEY, s(reservation.getIdempotencyKey())));
  }

  private static String stringValue(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    return value == null ? null : value.s();
  }

  private static Long longValue(Map<String, AttributeValue> item, String field) {
    AttributeValue value = item.get(field);
    return value == null || value.n() == null ? null : Long.parseLong(value.n());
  }

  private static Instant instantValue(Map<String, AttributeValue> item, String field) {
    Long epochMilli = longValue(item, field);
    return epochMilli == null ? null : Instant.ofEpochMilli(epochMilli);
  }

  private static AttributeValue s(String value) { return AttributeValue.fromS(value); }

  private static AttributeValue n(long value) { return AttributeValue.fromN(Long.toString(value)); }
}
