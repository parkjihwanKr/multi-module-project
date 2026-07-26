package com.memecommerce.inventory.infra.export.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import com.memecommerce.inventory.domain.exception.InventoryCustomException;
import com.memecommerce.inventory.domain.exception.InventoryExceptionCode;
import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

public class InventoryQueryOutboundAdapterV1 {
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_AVAILABLE_QTY = "availableQty";
  public static final String FIELD_RESERVED_QTY = "reservedQty";
  public static final String FIELD_TOTAL_QTY = "totalQty";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";
  
  private final DynamoDbClient ddb;
  private final String table;
  private final InventoryOutboundValidator validator;

  public InventoryQueryOutboundAdapterV1(
      DynamoDbClient ddb, String table, InventoryOutboundValidator validator) {
    this.ddb = ddb;
    this.table = table;
    this.validator = validator;
  }

  public Optional<Inventory> findById(String productId) {
    validator.validProductId(productId);

    GetItemResponse res = ddb.getItem(GetItemRequest.builder()
        .tableName(table)
        .key(Map.of(FIELD_PRODUCT_ID, AttributeValue.fromS(productId)))
        .consistentRead(true)
        .build());

    if (res == null || !res.hasItem() || res.item() == null || res.item().isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(toDomain(res.item()));
  }

  private static Inventory toDomain(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }

    String productId = stringValue(attrs, FIELD_PRODUCT_ID);
    Long availableQty = longValue(attrs, FIELD_AVAILABLE_QTY);

    if (productId == null || productId.isBlank() || availableQty == null) {
      throw new InventoryCustomException(InventoryExceptionCode.NOT_FOUND);
    }

    return Inventory.builder()
        .productId(productId)
        .availableQty(availableQty)
        .reservedQty(longValue(attrs, FIELD_RESERVED_QTY))
        .totalQty(longValue(attrs, FIELD_TOTAL_QTY))
        .createdAt(instantEpochMillisValue(attrs, FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(attrs, FIELD_UPDATED_AT))
        .ver(longValue(attrs, FIELD_VER))
        .build();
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
