package com.memecommerce.reservation.infra.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class InventoryReservationAtomicRepositoryImplV1 implements
    InventoryReservationAtomicRepositoryV1 {

  private final String inventoryReservationTable;
  private final DynamoDbClient dynamoDbClient;

  public InventoryReservationAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String inventoryReservationTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.inventoryReservationTable = inventoryReservationTable;
  }

  @Override
  public InventoryReservation release(
      InventoryReservation updated, String expectedIdempotencyKey) {

    if (updated == null)
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "reservation");

    if (expectedIdempotencyKey == null || expectedIdempotencyKey.isEmpty())
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "idempotencyKey");

    if (updated.getOrderId() == null || updated.getOrderId().isBlank())
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "orderId");

    // status == HELD AND (attribute_not_exists(idempotencyKey) OR idempotencyKey == :k)
    String heldCode = InventoryReservationStatus.HELD.getCode();

    Map<String, String> names = new HashMap<>();
    names.put("#pk", "orderId");
    names.put("#s", "status");
    names.put("#ik", "idempotencyKey");
    names.put("#u", "updatedAt");
    names.put("#r", "releasedAt");
    names.put("#v", "ver");

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":held", AttributeValue.builder().s(heldCode).build());
    values.put(":k", AttributeValue.builder().s(expectedIdempotencyKey).build());
    values.put(":inc", AttributeValue.builder().n("1").build());

    values.put(":newStatus", AttributeValue.builder()
        .s(updated.getStatus().getCode())
        .build());

    String nowMs = Long.toString(updated.getUpdatedAt().toEpochMilli());
    values.put(":now", AttributeValue.builder().n(nowMs).build());
    values.put(":releasedAt", AttributeValue.builder().n(nowMs).build());

    // releasedAt 업데이트 포함
    String updateExpr =
        "SET #s = :newStatus, #u = :now, #r = :releasedAt, #ik = :k " +
            "ADD #v :inc";

    String conditionExpr =
        "attribute_exists(#pk) " +
            "AND #s = :held " +
            "AND (attribute_not_exists(#ik) OR #ik = :k)";

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryReservationTable)
        .key(Map.of("orderId", AttributeValue.builder().s(updated.getOrderId()).build()))
        .updateExpression(updateExpr)
        .conditionExpression(conditionExpr)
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
}
