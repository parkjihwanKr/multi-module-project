package com.memecommerce.inventory.infra.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.constants.InventoryDdbConstants;
import com.memecommerce.inventory.infra.mapper.InventoryItemMapper;
import com.memecommerce.inventory.infra.validator.InventoryValidator;
import com.memecommerce.inventory.port.repository.InventoryAtomicRepositoryV1;
import com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand;
import com.memecommerce.inventory.port.usecase.command.RestockInventoryCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class InventoryAtomicRepositoryImplV1 implements InventoryAtomicRepositoryV1 {
  private final DynamoDbClient ddb;
  private final String table;
  private final InventoryValidator validator;

  public InventoryAtomicRepositoryImplV1(
      DynamoDbClient ddb, String table, InventoryValidator validator) {
    if (validator == null) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_OBJECT, "validator");
    }
    validator.validDdb(ddb);
    validator.validTable(table);
    this.ddb = ddb;
    this.table = table;
    this.validator = validator;
  }

  /** HOLD: available -= qty, reserved += qty */
  @Override
  public Inventory reserve(ReserveInventoryCommand command, Instant now) {
    // 0) 상수 선언
    final String productId = command.getProductId();
    final long qty = command.getQty();

    // 1) Validator 검증
    validator.validProductId(productId);
    validator.validPositiveQty(qty);
    validator.validNow(now);

    // 2) DDB 수정 요청 조립
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(productId))
        .updateExpression(InventoryDdbConstants.UPDATE_RESERVE)
        .conditionExpression(InventoryDdbConstants.CONDITION_EXISTS_AND_AVAILABLE_GTE_QTY)
        .expressionAttributeNames(Map.of(
            InventoryDdbConstants.NAME_PK, InventoryDdbConstants.FIELD_PRODUCT_ID,
            InventoryDdbConstants.NAME_AVAILABLE_QTY, InventoryDdbConstants.FIELD_AVAILABLE_QTY,
            InventoryDdbConstants.NAME_RESERVED_QTY, InventoryDdbConstants.FIELD_RESERVED_QTY,
            InventoryDdbConstants.NAME_UPDATED_AT, InventoryDdbConstants.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            InventoryDdbConstants.VALUE_QTY, n(qty),
            InventoryDdbConstants.VALUE_ZERO, n(0L),
            InventoryDdbConstants.VALUE_NOW, n(now)))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      // 3) 요청 및 응답
      UpdateItemResponse res = ddb.updateItem(req);
      return InventoryItemMapper.toDomain(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_ENOUGH_STOCK);
    }
  }

  /** CONFIRM/CONSUME: reserved -= qty */
  @Override
  public Inventory consume(String productId, Long qty, Instant now) {
    validator.validProductId(productId);
    validator.validPositiveQty(qty);
    validator.validNow(now);

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(productId))
        .updateExpression(InventoryDdbConstants.UPDATE_CONSUME)
        .conditionExpression(InventoryDdbConstants.CONDITION_EXISTS_AND_RESERVED_GTE_QTY)
        .expressionAttributeNames(Map.of(
            InventoryDdbConstants.NAME_PK, InventoryDdbConstants.FIELD_PRODUCT_ID,
            InventoryDdbConstants.NAME_RESERVED_QTY, InventoryDdbConstants.FIELD_RESERVED_QTY,
            InventoryDdbConstants.NAME_UPDATED_AT, InventoryDdbConstants.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            InventoryDdbConstants.VALUE_QTY, n(qty),
            InventoryDdbConstants.VALUE_ZERO, n(0L),
            InventoryDdbConstants.VALUE_NOW, n(now)))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return InventoryItemMapper.toDomain(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_ENOUGH_STOCK);
    }
  }

  /** RELEASE/EXPIRE: reserved -= qty, available += qty */
  @Override
  public Inventory release(String productId, Long qty, Instant now) {
    validator.validProductId(productId);
    validator.validPositiveQty(qty);
    validator.validNow(now);

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(productId))
        .updateExpression(InventoryDdbConstants.UPDATE_RELEASE)
        .conditionExpression(InventoryDdbConstants.CONDITION_EXISTS_AND_RESERVED_GTE_QTY)
        .expressionAttributeNames(Map.of(
            InventoryDdbConstants.NAME_PK, InventoryDdbConstants.FIELD_PRODUCT_ID,
            InventoryDdbConstants.NAME_AVAILABLE_QTY, InventoryDdbConstants.FIELD_AVAILABLE_QTY,
            InventoryDdbConstants.NAME_RESERVED_QTY, InventoryDdbConstants.FIELD_RESERVED_QTY,
            InventoryDdbConstants.NAME_UPDATED_AT, InventoryDdbConstants.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            InventoryDdbConstants.VALUE_QTY, n(qty),
            InventoryDdbConstants.VALUE_ZERO, n(0L),
            InventoryDdbConstants.VALUE_NOW, n(now)))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return InventoryItemMapper.toDomain(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_ENOUGH_STOCK);
    }
  }

  @Override
  public Inventory refundRestock(RestockInventoryCommand command, Instant now) {
    // 0) 상수 선언
    final String productId = command.getProductId();
    final long qty = command.getQty();
    final String idempotencyKey = command.getRefundIdemKey();

    // 1) Validator 검증
    validator.validProductId(productId);
    validator.validPositiveQty(qty);
    validator.validNow(now);
    if (idempotencyKey == null || idempotencyKey.isBlank()) {
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "idempotencyKey");
    }

    // 2) DDB 수정 요청 조립
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(productId))
        .updateExpression(InventoryDdbConstants.UPDATE_REFUND_RESTOCK)
        .conditionExpression(InventoryDdbConstants.CONDITION_REFUND_RESTOCK_NOT_PROCESSED)
        .expressionAttributeNames(Map.of(
            InventoryDdbConstants.NAME_PK, InventoryDdbConstants.FIELD_PRODUCT_ID,
            InventoryDdbConstants.NAME_AVAILABLE_QTY, InventoryDdbConstants.FIELD_AVAILABLE_QTY,
            InventoryDdbConstants.NAME_UPDATED_AT, InventoryDdbConstants.FIELD_UPDATED_AT,
            InventoryDdbConstants.NAME_REFUND_RESTOCK_KEYS,
            InventoryDdbConstants.FIELD_REFUND_RESTOCK_KEYS))
        .expressionAttributeValues(Map.of(
            InventoryDdbConstants.VALUE_QTY, n(qty),
            InventoryDdbConstants.VALUE_ZERO, n(0L),
            InventoryDdbConstants.VALUE_NOW, n(now),
            InventoryDdbConstants.VALUE_REFUND_KEY, AttributeValue.fromS(idempotencyKey),
            InventoryDdbConstants.VALUE_REFUND_KEY_SET,
            AttributeValue.builder().ss(idempotencyKey).build()))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    // 3) 요청 및 응답
    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return InventoryItemMapper.toDomain(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 3-1) PK를 통한 Inventory 조회
      Map<String, AttributeValue> item = ddb.getItem(g -> g
              .tableName(table)
              .key(pk(productId)))
          .item();

      // 3-2) pk == productId 아이템이 null | 빈 객체일 때 -> NOT_FOUND
      if (item == null || item.isEmpty())
        throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);

      // 3-3) 3-2 상황에 따라 보상 로직 수행 : 재고를 반환
      AttributeValue restockKeys = item.get(InventoryDdbConstants.FIELD_REFUND_RESTOCK_KEYS);
      if (restockKeys != null
          && restockKeys.ss() != null
          && restockKeys.ss().contains(idempotencyKey)) {
        return InventoryItemMapper.toDomain(item);
      }
      throw new InventoryCustomException(InventoryExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public Inventory put(Inventory inventory) {
    validator.validInventory(inventory);

    try {
      ddb.putItem(builderPutRequest(inventory));
      return inventory;
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }
  }

  private PutItemRequest builderPutRequest(Inventory inventory) {
    return PutItemRequest.builder()
        .tableName(table)
        .item(InventoryItemMapper.toItem(inventory))
        .conditionExpression(InventoryDdbConstants.CONDITION_EXISTS)
        .expressionAttributeNames(
            Map.of(InventoryDdbConstants.NAME_PK, InventoryDdbConstants.FIELD_PRODUCT_ID))
        .build();
  }

  private Map<String, AttributeValue> pk(String productId) {
    return Map.of(InventoryDdbConstants.FIELD_PRODUCT_ID, AttributeValue.fromS(productId));
  }

  private static AttributeValue n(long v) {
    return InventoryItemMapper.numberValue(v);
  }

  private static AttributeValue n(Instant v) {
    return InventoryItemMapper.instantValue(v);
  }
}
