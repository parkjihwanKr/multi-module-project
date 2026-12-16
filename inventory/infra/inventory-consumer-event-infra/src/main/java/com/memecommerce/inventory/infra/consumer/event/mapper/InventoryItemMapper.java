package com.memecommerce.inventory.infra.consumer.event.mapper;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.consumer.event.constants.InventoryDdbConstants;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class InventoryItemMapper {
  protected InventoryItemMapper() {}

  public static Map<String, AttributeValue> toItem(Inventory inventory) {
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(
        InventoryDdbConstants.FIELD_ID,
        AttributeValue.fromS(inventory.getInventoryId()));
    item.put("productId", AttributeValue.fromS(inventory.getBaseProductId()));
    item.put(
        InventoryDdbConstants.FIELD_AVAILABLE_QTY,
        numberValue(inventory.getAvailableQty()));

    putNumberIfNotNull(item, InventoryDdbConstants.FIELD_RESERVED_QTY, inventory.getReservedQty());
    putNumberIfNotNull(item, InventoryDdbConstants.FIELD_TOTAL_QTY, inventory.getTotalQty());
    putInstantIfNotNull(item, InventoryDdbConstants.FIELD_CREATED_AT, inventory.getCreatedAt());
    putInstantIfNotNull(item, InventoryDdbConstants.FIELD_UPDATED_AT, inventory.getUpdatedAt());
    putNumberIfNotNull(item, InventoryDdbConstants.FIELD_VER, inventory.getVer());

    return item;
  }

  public static Inventory toDomain(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }

    String productId = stringValue(attrs, InventoryDdbConstants.FIELD_ID);
    Long availableQty = longValue(attrs, InventoryDdbConstants.FIELD_AVAILABLE_QTY);

    if (productId == null || productId.isBlank() || availableQty == null) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }

    return Inventory.builder()
        .productId(productId)
        .availableQty(availableQty)
        .reservedQty(longValue(attrs, InventoryDdbConstants.FIELD_RESERVED_QTY))
        .totalQty(longValue(attrs, InventoryDdbConstants.FIELD_TOTAL_QTY))
        .createdAt(instantEpochMillisValue(attrs, InventoryDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(attrs, InventoryDdbConstants.FIELD_UPDATED_AT))
        .ver(longValue(attrs, InventoryDdbConstants.FIELD_VER))
        .build();
  }

  public static AttributeValue numberValue(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  public static AttributeValue instantValue(Instant value) {
    return numberValue(value.toEpochMilli());
  }

  private static void putNumberIfNotNull(
      Map<String, AttributeValue> item, String fieldName, Long value) {
    if (value != null) {
      item.put(fieldName, numberValue(value));
    }
  }

  private static void putInstantIfNotNull(
      Map<String, AttributeValue> item, String fieldName, Instant value) {
    if (value != null) {
      item.put(fieldName, instantValue(value));
    }
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    String value = attributeValue.s();
    return value == null || value.isBlank() ? null : value;
  }

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  private static Instant instantEpochMillisValue(
      Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }
}
