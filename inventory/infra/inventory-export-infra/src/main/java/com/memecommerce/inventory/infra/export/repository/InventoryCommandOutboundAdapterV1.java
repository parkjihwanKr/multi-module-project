package com.memecommerce.inventory.infra.export.repository;

import static com.memecommerce.inventory.infra.export.constants.InventoryDdbExpressions.CONDITION_AVAILABLE_QTY_AND_VER;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbExpressions.CONDITION_RESERVED_QTY_AND_VER;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbExpressions.UPDATE_RELEASE;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbExpressions.UPDATE_RESERVE;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_AVAILABLE_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_CREATED_AT;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_PRODUCT_ID;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_RESERVED_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_TOTAL_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_UPDATED_AT;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_VER;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_AVAILABLE_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_PRODUCT_ID;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_RESERVED_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_UPDATED_AT;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_VER;
import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import com.memecommerce.inventory.port.export.usecase.command.ReleaseInventoryCommand;
import com.memecommerce.inventory.port.export.usecase.command.ReserveInventoryCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class InventoryCommandOutboundAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final InventoryOutboundValidator validator;

  public InventoryCommandOutboundAdapterV1(
      DynamoDbClient dynamoDbClient, String table, InventoryOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public Inventory reserve(ReserveInventoryCommand command, Instant now) {
    validator.validateReserve(command, now);
    return update(
        command.getProductId(),
        command.getQuantity(),
        command.getExpectedVer(),
        UPDATE_RESERVE,
        CONDITION_AVAILABLE_QTY_AND_VER,
        now);
  }

  public Inventory release(ReleaseInventoryCommand command, Instant now) {
    validator.validateRelease(command, now);
    return update(
        command.getProductId(),
        command.getQuantity(),
        command.getExpectedVer(),
        UPDATE_RELEASE,
        CONDITION_RESERVED_QTY_AND_VER,
        now);
  }

  private Inventory update(
      String productId,
      long quantity,
      long expectedVer,
      String updateExpression,
      String conditionExpression,
      Instant now) {
    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(table)
              .key(Map.of(FIELD_PRODUCT_ID, AttributeValue.fromS(productId)))
              .updateExpression(updateExpression)
              .conditionExpression(conditionExpression)
              .expressionAttributeNames(Map.of(
                  NAME_PRODUCT_ID, FIELD_PRODUCT_ID,
                  NAME_AVAILABLE_QTY, FIELD_AVAILABLE_QTY,
                  NAME_RESERVED_QTY, FIELD_RESERVED_QTY,
                  NAME_UPDATED_AT, FIELD_UPDATED_AT,
                  NAME_VER, FIELD_VER))
              .expressionAttributeValues(Map.of(
                  ":qty", numberValue(quantity),
                  ":expectedVer", numberValue(expectedVer),
                  ":zero", numberValue(0L),
                  ":one", numberValue(1L),
                  ":now", numberValue(now.toEpochMilli())))
              .returnValues(ReturnValue.ALL_NEW)
              .build());
      return toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_ENOUGH_STOCK);
    }
  }

  private static Inventory toDomain(Map<String, AttributeValue> attributes) {
    if (attributes == null || attributes.isEmpty()) {
      throw new InventoryCustomException(InventoryExceptionCode.FAILED_RETURN_ALL_NEW);
    }
    return Inventory.builder()
        .productId(stringValue(attributes, FIELD_PRODUCT_ID))
        .availableQty(longValue(attributes, FIELD_AVAILABLE_QTY))
        .reservedQty(longValue(attributes, FIELD_RESERVED_QTY))
        .totalQty(longValue(attributes, FIELD_TOTAL_QTY))
        .createdAt(instantValue(attributes, FIELD_CREATED_AT))
        .updatedAt(instantValue(attributes, FIELD_UPDATED_AT))
        .ver(longValue(attributes, FIELD_VER))
        .build();
  }

  private static String stringValue(Map<String, AttributeValue> attributes, String fieldName) {
    AttributeValue value = attributes.get(fieldName);
    return value == null ? null : value.s();
  }

  private static Long longValue(Map<String, AttributeValue> attributes, String fieldName) {
    AttributeValue value = attributes.get(fieldName);
    return value == null || value.n() == null ? null : Long.parseLong(value.n());
  }

  private static Instant instantValue(Map<String, AttributeValue> attributes, String fieldName) {
    Long epochMilli = longValue(attributes, fieldName);
    return epochMilli == null ? null : Instant.ofEpochMilli(epochMilli);
  }

  private static AttributeValue numberValue(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
