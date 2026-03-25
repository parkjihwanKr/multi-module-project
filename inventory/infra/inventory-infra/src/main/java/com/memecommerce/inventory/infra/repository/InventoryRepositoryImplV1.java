package com.memecommerce.inventory.infra.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.port.repository.InventoryRepositoryV1;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.annotations.NotNull;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

@Deprecated(since = "2026-01-24", forRemoval = true)
public class InventoryRepositoryImplV1 implements InventoryRepositoryV1 {

  private static final String PRODUCT_ID = "productId";
  private static final String AVAILABLE_QTY = "availableQty";
  private static final String RESERVED_QTY = "reservedQty";
  private static final String TOTAL_QTY = "totalQty";
  private static final String CREATED_AT = "createdAt";
  private static final String UPDATED_AT = "updatedAt";
  private static final String VER = "ver";

  private final DynamoDbClient ddb;
  private final String inventoryTable;

  public InventoryRepositoryImplV1(@NotNull DynamoDbClient ddb, @NotNull String inventoryTable) {
    if (ddb == null) throw new IllegalArgumentException("ddb is required");
    if (inventoryTable == null || inventoryTable.isBlank())
      throw new IllegalArgumentException("inventoryTable is required");
    this.ddb = ddb;
    this.inventoryTable = inventoryTable;
  }

  @Override
  public Inventory decrease(@NotNull String productId, long stock) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
    if (stock <= 0)
      throw new IllegalArgumentException("stock must be positive");

    Instant now = Instant.now();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(Map.of(PRODUCT_ID, s(productId)))
        // 원자적 차감 + updatedAt 갱신 (+ ver 1증가: 필요 없으면 ", #ver = if_not_exists(#ver,:zero) + :one" 제거)
        .updateExpression("SET #avail = #avail - :q, #updatedAt = :now, #ver = if_not_exists(#ver,:zero) + :one")
        // 존재 + 재고 충분 조건
        .conditionExpression("attribute_exists(#pk) AND #avail >= :q")
        .expressionAttributeNames(Map.of(
            "#pk", PRODUCT_ID,
            "#avail", AVAILABLE_QTY,
            "#updatedAt", UPDATED_AT,
            "#ver", VER
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(stock),
            ":now", n(now.toEpochMilli()),
            ":zero", n(0L),
            ":one", n(1L)
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      Map<String, AttributeValue> attrs = res.attributes();
      if (attrs == null || attrs.isEmpty())
        throw new InventoryCustomException(InventoryExceptionCode.FAILED_RETURN_ALL_NEW);
      return fromItem(attrs);

    } catch (ConditionalCheckFailedException e) {
      // NOT_FOUND vs OUT_OF_STOCK 구분
      if (!existsInventory(productId))
        throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
      throw new InventoryCustomException(InventoryExceptionCode.OUT_OF_STOCK);
    }
  }

  @Override
  public void increase(@NotNull String productId, long stock) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
    if (stock <= 0)
      throw new IllegalArgumentException("stock must be positive");

    Instant now = Instant.now();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(Map.of(PRODUCT_ID, s(productId)))
        .updateExpression("SET #avail = #avail + :q, #updatedAt = :now, #ver = if_not_exists(#ver,:zero) + :one")
        .conditionExpression("attribute_exists(#pk)")
        .expressionAttributeNames(Map.of(
            "#pk", PRODUCT_ID,
            "#avail", AVAILABLE_QTY,
            "#updatedAt", UPDATED_AT,
            "#ver", VER
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(stock),
            ":now", n(now.toEpochMilli()),
            ":zero", n(0L),
            ":one", n(1L)
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .returnValues(ReturnValue.NONE)
        .build();

    try {
      ddb.updateItem(req);
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }
  }

  @Override
  public Optional<Inventory> findById(@NotNull String productId) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");

    GetItemRequest req = GetItemRequest.builder()
        .tableName(inventoryTable)
        .key(Map.of(PRODUCT_ID, s(productId)))
        .consistentRead(true)
        .build();

    GetItemResponse res = ddb.getItem(req);
    if (res == null || !res.hasItem() || res.item() == null || res.item().isEmpty())
      return Optional.empty();

    return Optional.of(fromItem(res.item()));
  }

  @Override
  public void create(@NotNull Inventory inventory) {
    if (inventory == null) throw new IllegalArgumentException("inventory is required");
    if (inventory.getProductId() == null || inventory.getProductId().isBlank())
      throw new IllegalArgumentException("productId is required");

    PutItemRequest req = PutItemRequest.builder()
        .tableName(inventoryTable)
        .item(toItem(inventory))
        // 최초 생성만 허용
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", PRODUCT_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      ddb.putItem(req);
    } catch (ConditionalCheckFailedException dup) {
      throw new InventoryCustomException(InventoryExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public Inventory overwrite(String productId, long stock) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
    if (stock < 0)
      throw new IllegalArgumentException("stock must be non-negative");

    Instant now = Instant.now();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(Map.of(PRODUCT_ID, s(productId)))
        // 정책: available=stock, reserved=0, total=stock (+ updatedAt, + ver++)
        .updateExpression("SET #avail = :a, #reserved = :r, #total = :t, #updatedAt = :now, #ver = if_not_exists(#ver,:zero) + :one")
        .conditionExpression("attribute_exists(#pk)")
        .expressionAttributeNames(Map.of(
            "#pk", PRODUCT_ID,
            "#avail", AVAILABLE_QTY,
            "#reserved", RESERVED_QTY,
            "#total", TOTAL_QTY,
            "#updatedAt", UPDATED_AT,
            "#ver", VER
        ))
        .expressionAttributeValues(Map.of(
            ":a", n(stock),
            ":r", n(0L),
            ":t", n(stock),
            ":now", n(now.toEpochMilli()),
            ":zero", n(0L),
            ":one", n(1L)
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      Map<String, AttributeValue> attrs = res.attributes();
      if (attrs == null || attrs.isEmpty())
        throw new InventoryCustomException(InventoryExceptionCode.FAILED_RETURN_ALL_NEW);
      return fromItem(attrs);

    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }
  }

  // ===== helpers =====

  private static AttributeValue s(String v) {
    return AttributeValue.builder().s(v).build();
  }

  private static AttributeValue n(long v) {
    return AttributeValue.builder().n(Long.toString(v)).build();
  }

  private static long getLong(Map<String, AttributeValue> item, String key, long def) {
    AttributeValue av = item.get(key);
    if (av == null || av.n() == null) return def;
    try {
      return Long.parseLong(av.n());
    } catch (NumberFormatException e) {
      return def;
    }
  }

  private static Instant getInstantMillis(Map<String, AttributeValue> item, String key) {
    long v = getLong(item, key, 0L);
    return v > 0 ? Instant.ofEpochMilli(v) : null;
  }

  private static Map<String, AttributeValue> toItem(Inventory inv) {
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(PRODUCT_ID, s(inv.getProductId()));
    item.put(AVAILABLE_QTY, n(nullToZero(inv.getAvailableQty())));
    item.put(RESERVED_QTY, n(nullToZero(inv.getReservedQty())));
    item.put(TOTAL_QTY, n(nullToZero(inv.getTotalQty())));

    // createdAt/updatedAt 초기화
    long createdAt = inv.getCreatedAt() != null
        ? inv.getCreatedAt().toEpochMilli()
        : Instant.now().toEpochMilli();

    long updatedAt = inv.getUpdatedAt() != null
        ? inv.getUpdatedAt().toEpochMilli()
        : createdAt;

    item.put(CREATED_AT, n(createdAt));
    item.put(UPDATED_AT, n(updatedAt));

    // ver: low-level에선 자동 관리가 없으니 초기값을 넣어두는 편이 좋음(원치 않으면 제거)
    long ver = inv.getVer() != null ? inv.getVer() : 1L;
    item.put(VER, n(ver));

    return item;
  }

  private static Inventory fromItem(Map<String, AttributeValue> item) {
    String productId = item.get(PRODUCT_ID) != null ? item.get(PRODUCT_ID).s() : null;

    Long availableQty = getLong(item, AVAILABLE_QTY, 0L);
    Long reservedQty = getLong(item, RESERVED_QTY, 0L);
    Long totalQty = getLong(item, TOTAL_QTY, 0L);
    Instant createdAt = getInstantMillis(item, CREATED_AT);
    Instant updatedAt = getInstantMillis(item, UPDATED_AT);
    Long ver = getLong(item, VER, 0L);

    // Builder로 조립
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

  private boolean existsInventory(String productId) {
    GetItemRequest get = GetItemRequest.builder()
        .tableName(inventoryTable)
        .key(Map.of(PRODUCT_ID, s(productId)))
        .consistentRead(false)
        .projectionExpression(PRODUCT_ID)
        .build();

    GetItemResponse res = ddb.getItem(get);
    return res != null && res.hasItem() && res.item() != null && !res.item().isEmpty();
  }

  private static long nullToZero(Long v) {
    return v == null ? 0L : v;
  }
}
