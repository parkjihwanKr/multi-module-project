package com.memecommerce.inventory.infra.export.repository;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import com.memecommerce.inventory.port.export.usecase.command.CreateInventoryCommand;
import com.memecommerce.inventory.port.export.usecase.command.ReleaseInventoryCommand;
import com.memecommerce.inventory.port.export.usecase.command.ReserveInventoryCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbExpressions.CONDITION_AVAILABLE_QTY_AND_VER;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbExpressions.CONDITION_RESERVED_QTY_AND_VER;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbExpressions.UPDATE_RELEASE;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbExpressions.UPDATE_RESERVE;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_AVAILABLE_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_CREATED_AT;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_ID;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_RESERVED_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_TOTAL_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_UPDATED_AT;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbSchema.FIELD_VER;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_AVAILABLE_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_ID;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_RESERVED_QTY;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_UPDATED_AT;
import static com.memecommerce.inventory.infra.export.constants.InventoryDdbTokens.NAME_VER;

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

  public Inventory create(CreateInventoryCommand command, Instant now) {
    Objects.requireNonNull(command);
    Objects.requireNonNull(now);
    Map<String, AttributeValue> item = new HashMap<>(Map.ofEntries(
        Map.entry(FIELD_ID, AttributeValue.fromS(command.getInventoryId())),
        Map.entry("productId", AttributeValue.fromS(command.getProductId())),
        Map.entry("color", AttributeValue.fromS(command.getColor())),
        Map.entry("size", AttributeValue.fromS(command.getSize())),
        Map.entry("initialQty", numberValue(command.getQuantity())),
        Map.entry(FIELD_AVAILABLE_QTY, numberValue(command.getQuantity())),
        Map.entry(FIELD_RESERVED_QTY, numberValue(0)),
        Map.entry(FIELD_TOTAL_QTY, numberValue(command.getQuantity())),
        Map.entry(FIELD_CREATED_AT, numberValue(now.toEpochMilli())),
        Map.entry(FIELD_UPDATED_AT, numberValue(now.toEpochMilli())),
        Map.entry(FIELD_VER, numberValue(1))));
    if (command.getSourceOutboxId() != null)
      item.put("sourceOutboxId", AttributeValue.fromS(command.getSourceOutboxId()));
    try {
      dynamoDbClient.putItem(PutItemRequest.builder()
          .tableName(table).item(item).conditionExpression("attribute_not_exists(id)").build());
      return toDomain(item);
    } catch (ConditionalCheckFailedException exception) {
      Map<String, AttributeValue> existing = dynamoDbClient.getItem(
          GetItemRequest.builder().tableName(table)
              .key(Map.of(FIELD_ID, AttributeValue.fromS(command.getInventoryId())))
              .consistentRead(true).build()).item();
      if (existing == null || !item.get("initialQty").equals(existing.get("initialQty"))
          || !item.get("productId").equals(existing.get("productId"))
          || (command.getSourceOutboxId() != null
              && !item.get("sourceOutboxId").equals(existing.get("sourceOutboxId"))))
        throw new IllegalStateException("이미 생성된 옵션 재고의 초기 수량이 다릅니다.", exception);
      // 재전달 시 현재 수량을 그대로 반환한다.
      return toDomain(existing);
    }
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

  public void deleteFailedFileDraft(String productId, String sourceOutboxId) {
    ValidationAssert.requireNonBlank("productId", productId);
    ValidationAssert.requireNonBlank("sourceOutboxId", sourceOutboxId);
    Map<String, AttributeValue> cursor = null;
    do {
      var page = dynamoDbClient.scan(ScanRequest.builder()
          .tableName(table).consistentRead(true).exclusiveStartKey(cursor)
          .filterExpression("productId = :product AND sourceOutboxId = :source")
          .expressionAttributeValues(Map.of(":product", AttributeValue.fromS(productId),
              ":source", AttributeValue.fromS(sourceOutboxId))).build());
      for (var item : page.items()) {
        // 다른 업로드 흐름이나 예약된 재고는 삭제하지 않는다.
        dynamoDbClient.deleteItem(DeleteItemRequest.builder()
            .tableName(table).key(Map.of(FIELD_ID, item.get(FIELD_ID)))
            .conditionExpression("attribute_not_exists(id) OR (sourceOutboxId = :source AND reservedQty = :zero)")
            .expressionAttributeValues(Map.of(":source", AttributeValue.fromS(sourceOutboxId),
                ":zero", numberValue(0))).build());
      }
      cursor = page.lastEvaluatedKey();
    } while (cursor != null && !cursor.isEmpty());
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
              .key(Map.of(FIELD_ID, AttributeValue.fromS(productId)))
              .updateExpression(updateExpression)
              .conditionExpression(conditionExpression)
              .expressionAttributeNames(Map.of(
                  NAME_ID, FIELD_ID,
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
        .productId(stringValue(attributes, FIELD_ID))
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
