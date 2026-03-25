package com.memecommerce.inventory.infra.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.constants.InventoryConstants;
import com.memecommerce.inventory.port.repository.InventoryTxnRepositoryV1;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

public class InventoryTxnRepositoryImplV1 implements InventoryTxnRepositoryV1 {
  private final DynamoDbClient ddb;
  private final String inventoryTable;

  public InventoryTxnRepositoryImplV1(DynamoDbClient ddb, String inventoryTable) {
    if (ddb == null) throw new IllegalArgumentException("ddb is required");
    if (inventoryTable == null || inventoryTable.isBlank())
      throw new IllegalArgumentException("inventoryTable is required");
    this.ddb = ddb;
    this.inventoryTable = inventoryTable;
  }

  @Override
  public Inventory decrease(String productId, long stock) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
    if (stock <= 0)
      throw new IllegalArgumentException("stock must be positive");

    long now = Instant.now().toEpochMilli();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(Map.of(InventoryConstants.PRODUCT_ID, s(productId)))
        .updateExpression("SET #avail = #avail - :q, #updatedAt = :now, #ver = if_not_exists(#ver,:zero) + :one")
        .conditionExpression("attribute_exists(#pk) AND #avail >= :q")
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID,
            "#avail", InventoryConstants.AVAILABLE_QTY,
            "#updatedAt", InventoryConstants.UPDATED_AT,
            "#ver", InventoryConstants.VER
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(stock),
            ":now", n(now),
            ":zero", n(0L),
            ":one", n(1L)
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return fromItem(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      // NOT_FOUND vs OUT_OF_STOCK 분리 필요하면 여기서 exists 조회(추가 1회) 또는 에러 통합
      throw new InventoryCustomException(InventoryExceptionCode.OUT_OF_STOCK);
    }
  }

  @Override
  public Inventory increase(String productId, long stock) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
    if (stock <= 0)
      throw new IllegalArgumentException("stock must be positive");

    long now = Instant.now().toEpochMilli();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(Map.of(InventoryConstants.PRODUCT_ID, s(productId)))
        .updateExpression("SET #avail = #avail + :q, #updatedAt = :now, #ver = if_not_exists(#ver,:zero) + :one")
        .conditionExpression("attribute_exists(#pk)")
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID,
            "#avail", InventoryConstants.AVAILABLE_QTY,
            "#updatedAt", InventoryConstants.UPDATED_AT,
            "#ver", InventoryConstants.VER
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(stock),
            ":now", n(now),
            ":zero", n(0L),
            ":one", n(1L)
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return fromItem(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public Inventory overwrite(String productId, long stock) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
    if (stock < 0)
      throw new IllegalArgumentException("stock must be non-negative");

    long now = Instant.now().toEpochMilli();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(Map.of(InventoryConstants.PRODUCT_ID, s(productId)))
        .updateExpression("SET #avail = :a, #reserved = :r, #total = :t, #updatedAt = :now, #ver = if_not_exists(#ver,:zero) + :one")
        .conditionExpression("attribute_exists(#pk)")
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID,
            "#avail", InventoryConstants.AVAILABLE_QTY,
            "#reserved", InventoryConstants.RESERVED_QTY,
            "#total", InventoryConstants.TOTAL_QTY,
            "#updatedAt", InventoryConstants.UPDATED_AT,
            "#ver", InventoryConstants.VER
        ))
        .expressionAttributeValues(Map.of(
            ":a", n(stock),
            ":r", n(0L),
            ":t", n(stock),
            ":now", n(now),
            ":zero", n(0L),
            ":one", n(1L)
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return fromItem(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }
  }

  private static AttributeValue s(String v) {
    return AttributeValue.builder().s(v).build();
  }

  private static AttributeValue n(long v) {
    return AttributeValue.builder().n(Long.toString(v)).build();
  }

  private static long getLong(Map<String, AttributeValue> item, String key, long def) {
    AttributeValue av = item == null ? null : item.get(key);
    if (av == null || av.n() == null) return def;
    try { return Long.parseLong(av.n()); } catch (Exception e) { return def; }
  }

  private static Instant getInstantMillis(Map<String, AttributeValue> item, String key) {
    long v = getLong(item, key, 0L);
    return v > 0 ? Instant.ofEpochMilli(v) : null;
  }

  private static Inventory fromItem(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty())
      throw new InventoryCustomException(InventoryExceptionCode.FAILED_RETURN_ALL_NEW);

    String productId = item.get(InventoryConstants.PRODUCT_ID) != null
        ? item.get(InventoryConstants.PRODUCT_ID).s() : null;

    Long availableQty = getLong(item, InventoryConstants.AVAILABLE_QTY, 0L);
    Long reservedQty = getLong(item, InventoryConstants.RESERVED_QTY, 0L);
    Long totalQty = getLong(item, InventoryConstants.TOTAL_QTY, 0L);
    Instant createdAt = getInstantMillis(item, InventoryConstants.CREATED_AT);
    Instant updatedAt = getInstantMillis(item, InventoryConstants.UPDATED_AT);
    Long ver = getLong(item, InventoryConstants.VER, 0L);

    return Inventory.Builder.builder()
        .productId(productId)
        .availableQty(availableQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver)
        .build();
  }
}
