package com.memecommerce.inventory.infra.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.constants.InventoryConstants;
import com.memecommerce.inventory.port.repository.InventoryAtomicRepositoryV1;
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

public class InventoryAtomicRepositoryImplV1 implements InventoryAtomicRepositoryV1 {
  private final DynamoDbClient ddb;
  private final String inventoryTable;

  public InventoryAtomicRepositoryImplV1(DynamoDbClient ddb, String inventoryTable) {
    if (ddb == null) throw new IllegalArgumentException("ddb is required");
    if (inventoryTable == null || inventoryTable.isBlank())
      throw new IllegalArgumentException("inventoryTable is required");
    this.ddb = ddb;
    this.inventoryTable = inventoryTable;
  }

  /** 관리자 보정: availableQty += qty */
  @Override
  public Inventory increaseAvail(String productId, Long qty) {
    validParam(productId, qty);
    long now = Instant.now().toEpochMilli();

    // availableQty가 없을 때도 안전(if_not_exists)
    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(pk(productId))
        .updateExpression("SET #avail = if_not_exists(#avail, :zero) + :q, #updatedAt = :now")
        .conditionExpression("attribute_exists(#pk)")
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID,
            "#avail", InventoryConstants.AVAILABLE_QTY,
            "#updatedAt", InventoryConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(qty),
            ":zero", n(0L),
            ":now", n(now)
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return mapToInventory(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }
  }

  /** 관리자 보정: availableQty -= qty */
  @Override
  public Inventory decreaseAvail(String productId, Long qty) {
    validParam(productId, qty);
    long now = Instant.now().toEpochMilli();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(pk(productId))
        .updateExpression("SET #avail = if_not_exists(#avail, :zero) - :q, #updatedAt = :now")
        .conditionExpression("attribute_exists(#pk) AND if_not_exists(#avail, :zero) >= :q")
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID,
            "#avail", InventoryConstants.AVAILABLE_QTY,
            "#updatedAt", InventoryConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(qty),
            ":zero", n(0L),
            ":now", n(now)
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return mapToInventory(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_ENOUGH_STOCK);
    }
  }

  /** HOLD: available -= qty, reserved += qty */
  @Override
  public Inventory reserve(String productId, Long qty) {
    validParam(productId, qty);
    long now = Instant.now().toEpochMilli();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(pk(productId))
        .updateExpression(
            "SET #avail = if_not_exists(#avail, :zero) - :q, " +
                "    #reserved = if_not_exists(#reserved, :zero) + :q, " +
                "    #updatedAt = :now"
        )
        .conditionExpression(
            "attribute_exists(#pk) AND if_not_exists(#avail, :zero) >= :q"
        )
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID,
            "#avail", InventoryConstants.AVAILABLE_QTY,
            "#reserved", InventoryConstants.RESERVED_QTY,
            "#updatedAt", InventoryConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(qty),
            ":zero", n(0L),
            ":now", n(now)
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return mapToInventory(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_ENOUGH_STOCK);
    }
  }

  /** CONFIRM/CONSUME: reserved -= qty */
  @Override
  public Inventory consume(String productId, Long qty) {
    validParam(productId, qty);
    long now = Instant.now().toEpochMilli();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(pk(productId))
        .updateExpression(
            "SET #reserved = if_not_exists(#reserved, :zero) - :q, #updatedAt = :now"
        )
        .conditionExpression(
            "attribute_exists(#pk) AND if_not_exists(#reserved, :zero) >= :q"
        )
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID,
            "#reserved", InventoryConstants.RESERVED_QTY,
            "#updatedAt", InventoryConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(qty),
            ":zero", n(0L),
            ":now", n(now)
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return mapToInventory(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_ENOUGH_STOCK);
    }
  }

  /** RELEASE/EXPIRE: reserved -= qty, available += qty */
  @Override
  public Inventory release(String productId, Long qty) {
    validParam(productId, qty);
    long now = Instant.now().toEpochMilli();

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(inventoryTable)
        .key(pk(productId))
        .updateExpression(
            "SET #avail = if_not_exists(#avail, :zero) + :q, " +
                "    #reserved = if_not_exists(#reserved, :zero) - :q, " +
                "    #updatedAt = :now"
        )
        .conditionExpression(
            "attribute_exists(#pk) AND if_not_exists(#reserved, :zero) >= :q"
        )
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID,
            "#avail", InventoryConstants.AVAILABLE_QTY,
            "#reserved", InventoryConstants.RESERVED_QTY,
            "#updatedAt", InventoryConstants.UPDATED_AT
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(qty),
            ":zero", n(0L),
            ":now", n(now)
        ))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = ddb.updateItem(req);
      return mapToInventory(res.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_ENOUGH_STOCK);
    }
  }

  @Override
  public Inventory restock(Inventory inventory) {
    validInventory(inventory);

    try {
      ddb.putItem(builderPutIfAbsentRequest(inventory));
      return inventory;
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public Inventory put(Inventory inventory) {
    validInventory(inventory);

    try {
      ddb.putItem(builderPutRequest(inventory));
      return inventory;
    } catch (ConditionalCheckFailedException e) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }
  }

  private PutItemRequest builderPutIfAbsentRequest(
      Inventory inventory) {

    return software.amazon.awssdk.services.dynamodb.model.PutItemRequest.builder()
        .tableName(inventoryTable)
        .item(toItem(inventory))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID
        ))
        .build();
  }

  private PutItemRequest builderPutRequest(Inventory inventory) {

    return software.amazon.awssdk.services.dynamodb.model.PutItemRequest.builder()
        .tableName(inventoryTable)
        .item(toItem(inventory))
        .conditionExpression("attribute_exists(#pk)")
        .expressionAttributeNames(Map.of(
            "#pk", InventoryConstants.PRODUCT_ID
        ))
        .build();
  }

  private Map<String, AttributeValue> toItem(Inventory inventory) {
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(InventoryConstants.PRODUCT_ID, AttributeValue.fromS(inventory.getProductId()));
    item.put(InventoryConstants.AVAILABLE_QTY, n(inventory.getAvailableQty()));

    if (inventory.getReservedQty() != null) {
      item.put(InventoryConstants.RESERVED_QTY, n(inventory.getReservedQty()));
    }
    if (inventory.getTotalQty() != null) {
      item.put(InventoryConstants.TOTAL_QTY, n(inventory.getTotalQty()));
    }
    if (inventory.getCreatedAt() != null) {
      item.put(InventoryConstants.CREATED_AT, n(inventory.getCreatedAt().toEpochMilli()));
    }
    if (inventory.getUpdatedAt() != null) {
      item.put(InventoryConstants.UPDATED_AT, n(inventory.getUpdatedAt().toEpochMilli()));
    }
    if (inventory.getVer() != null) {
      item.put(InventoryConstants.VER, n(inventory.getVer()));
    }

    return item;
  }

  private void validInventory(Inventory inventory) {
    if (inventory == null) {
      throw new InventoryCustomException(
          InventoryExceptionCode.REQUIRED_OBJECT, "inventory");
    }
    if (inventory.getProductId() == null || inventory.getProductId().isBlank()) {
      throw new InventoryCustomException(
          InventoryExceptionCode.REQUIRED_FIELDS, "productId");
    }
    if (inventory.getAvailableQty() == null) {
      throw new InventoryCustomException(
          InventoryExceptionCode.REQUIRED_FIELDS, "availableQty");
    }
  }

  // Helpers
  private Map<String, AttributeValue> pk(String productId) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put(InventoryConstants.PRODUCT_ID, AttributeValue.fromS(productId));
    return key;
  }

  private void validParam(String productId, Long qty) {
    if (productId == null || productId.isBlank())
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "productId");
    if (qty == null)
      throw new InventoryCustomException(InventoryExceptionCode.REQUIRED_FIELDS, "qty");
    if (qty <= 0)
      throw new InventoryCustomException(InventoryExceptionCode.QUANTITY_IS_POSITIVE);
  }

  private static AttributeValue n(long v) {
    return AttributeValue.fromN(Long.toString(v));
  }

  /**
   * Inventory 엔티티(immutable + Builder + InstantEpochMillisConverter + ver)에 맞춘 매핑.
   * - ReturnValue.ALL_NEW를 사용하므로 보통 전체 아이템이 들어오지만,
   *   일부 누락 가능성을 고려해 null 허용 필드도 있음.
   */
  private Inventory mapToInventory(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty())
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);

    String productId = getS(attrs, InventoryConstants.PRODUCT_ID);
    Long availableQty = getNLong(attrs, InventoryConstants.AVAILABLE_QTY);

    if (productId == null || productId.isBlank())
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    if (availableQty == null)
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);

    Long reservedQty = getNLong(attrs, InventoryConstants.RESERVED_QTY);
    Long totalQty = getNLong(attrs, InventoryConstants.TOTAL_QTY);

    Instant createdAt = getInstantEpochMillis(attrs, InventoryConstants.CREATED_AT);
    Instant updatedAt = getInstantEpochMillis(attrs, InventoryConstants.UPDATED_AT);

    Long ver = getNLong(attrs, InventoryConstants.VER);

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

  private static Instant getInstantEpochMillis(Map<String, AttributeValue> m, String key) {
    Long epoch = getNLong(m, key);
    return epoch == null ? null : Instant.ofEpochMilli(epoch);
  }

  private static String getS(Map<String, AttributeValue> m, String key) {
    AttributeValue v = m.get(key);
    return v == null ? null : v.s();
  }

  private static Long getNLong(Map<String, AttributeValue> m, String key) {
    AttributeValue v = m.get(key);
    if (v == null || v.n() == null) return null;
    return Long.parseLong(v.n());
  }
}
