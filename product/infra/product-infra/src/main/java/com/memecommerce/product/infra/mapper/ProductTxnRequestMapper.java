package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.infra.constants.ProductDdbConstants;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.Update;

public final class ProductTxnRequestMapper {
  private ProductTxnRequestMapper() {}

  public static Put buildCreateProductPut(
      String productTable, CreateTxnCommand cmd, String productId, Instant now, ProductStatus status) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(ProductDdbConstants.FIELD_ID, AttributeValue.fromS(productId));
    item.put(ProductDdbConstants.FIELD_USER_SUB, AttributeValue.fromS(cmd.getUserSub()));
    item.put(ProductDdbConstants.FIELD_OWNER_NICKNAME, AttributeValue.fromS(cmd.getOwnerNickname()));
    item.put(ProductDdbConstants.FIELD_NAME, AttributeValue.fromS(cmd.getName()));
    putNullableString(item, ProductDdbConstants.FIELD_DESCRIPTION, cmd.getDescription());
    item.put(ProductDdbConstants.FIELD_PRICE, AttributeValue.fromN(cmd.getPrice().toPlainString()));
    putNullableString(
        item,
        ProductDdbConstants.FIELD_CATEGORIES,
        cmd.getCategories() == null ? null : cmd.getCategories().getCode());
    item.put(ProductDdbConstants.FIELD_STATUS, AttributeValue.fromS(status.getCode()));
    item.put(
        ProductDdbConstants.FIELD_STATUS_CREATED_AT,
        AttributeValue.fromS(statusCreatedAt(status, now)));
    item.put(ProductDdbConstants.FIELD_CERT_VISIBILITY, AttributeValue.fromBool(cmd.isCertVisibility()));
    item.put(ProductDdbConstants.FIELD_CREATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    item.put(ProductDdbConstants.FIELD_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    putNullableString(item, ProductDdbConstants.FIELD_COVER_IMAGE_KEY, cmd.getCoverImageKey());
    putStringList(item, ProductDdbConstants.FIELD_IMAGE_KEY_LIST, cmd.getImageKeyList());
    putStringList(item, ProductDdbConstants.FIELD_CERTIFICATE_KEY_LIST, cmd.getCertificateKeyList());
    item.put(ProductDdbConstants.FIELD_PREVIOUS_STATUS, AttributeValue.builder().nul(true).build());

    return Put.builder()
        .tableName(productTable)
        .item(item)
        .conditionExpression(ProductDdbConstants.CONDITION_TXN_ATTRIBUTE_NOT_EXISTS_ID)
        .expressionAttributeNames(Map.of(ProductDdbConstants.NAME_ID, ProductDdbConstants.FIELD_ID))
        .build();
  }

  public static Put buildCreateInventoryPut(
      String inventoryTable, String productId, Long quantity, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(ProductDdbConstants.FIELD_PRODUCT_ID, AttributeValue.fromS(productId));
    item.put(ProductDdbConstants.FIELD_AVAILABLE_QTY, AttributeValue.fromN(Long.toString(quantity)));
    item.put(ProductDdbConstants.FIELD_RESERVED_QTY, AttributeValue.fromN("0"));
    item.put(ProductDdbConstants.FIELD_TOTAL_QTY, AttributeValue.fromN(Long.toString(quantity)));
    item.put(ProductDdbConstants.FIELD_CREATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    item.put(ProductDdbConstants.FIELD_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    return Put.builder()
        .tableName(inventoryTable)
        .item(item)
        .conditionExpression(ProductDdbConstants.CONDITION_TXN_ATTRIBUTE_NOT_EXISTS_PRODUCT_ID)
        .expressionAttributeNames(
            Map.of(ProductDdbConstants.NAME_PRODUCT_ID, ProductDdbConstants.FIELD_PRODUCT_ID))
        .build();
  }

  public static Put buildCreateUniqueNamePut(
      String productTable, String productId, String name, Instant now) {
    String uniqueId = ProductDdbConstants.UNIQUE_PRODUCT_NAME_PREFIX + normalizeName(name);

    Map<String, AttributeValue> item = new HashMap<>();
    item.put(ProductDdbConstants.FIELD_ID, AttributeValue.fromS(uniqueId));
    item.put(ProductDdbConstants.FIELD_PRODUCT_ID, AttributeValue.fromS(productId));
    item.put(ProductDdbConstants.FIELD_NAME, AttributeValue.fromS(name));
    item.put(ProductDdbConstants.FIELD_CREATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    return Put.builder()
        .tableName(productTable)
        .item(item)
        .conditionExpression(ProductDdbConstants.CONDITION_TXN_ATTRIBUTE_NOT_EXISTS_ID)
        .expressionAttributeNames(Map.of(ProductDdbConstants.NAME_ID, ProductDdbConstants.FIELD_ID))
        .build();
  }

  public static Update buildUpdateProduct(String productTable, UpdateTxnCommand cmd, Instant now) {
    Map<String, String> ean = new HashMap<>();
    Map<String, AttributeValue> eav = new HashMap<>();

    ean.put(ProductDdbConstants.NAME_ID, ProductDdbConstants.FIELD_ID);
    ean.put(ProductDdbConstants.NAME_USER_SUB, ProductDdbConstants.FIELD_USER_SUB);
    ean.put(ProductDdbConstants.NAME_NAME, ProductDdbConstants.FIELD_NAME);
    ean.put(ProductDdbConstants.NAME_DESCRIPTION, ProductDdbConstants.FIELD_DESCRIPTION);
    ean.put(ProductDdbConstants.NAME_PRICE, ProductDdbConstants.FIELD_PRICE);
    ean.put(ProductDdbConstants.NAME_CATEGORIES, ProductDdbConstants.FIELD_CATEGORIES);
    ean.put(ProductDdbConstants.NAME_STATUS, ProductDdbConstants.FIELD_STATUS);
    ean.put(ProductDdbConstants.NAME_COVER_IMAGE_KEY, ProductDdbConstants.FIELD_COVER_IMAGE_KEY);
    ean.put(ProductDdbConstants.NAME_IMAGE_KEY_LIST, ProductDdbConstants.FIELD_IMAGE_KEY_LIST);
    ean.put(ProductDdbConstants.NAME_CERTIFICATE_KEY_LIST, ProductDdbConstants.FIELD_CERTIFICATE_KEY_LIST);
    ean.put(ProductDdbConstants.NAME_CERT_VISIBILITY, ProductDdbConstants.FIELD_CERT_VISIBILITY);
    ean.put(ProductDdbConstants.NAME_UPDATED_AT, ProductDdbConstants.FIELD_UPDATED_AT);
    ean.put(ProductDdbConstants.NAME_STATUS_CREATED_AT, ProductDdbConstants.FIELD_STATUS_CREATED_AT);
    ean.put(ProductDdbConstants.NAME_PREVIOUS_STATUS, ProductDdbConstants.FIELD_PREVIOUS_STATUS);

    eav.put(ProductDdbConstants.VALUE_USER_SUB, AttributeValue.fromS(cmd.getUserSub()));
    eav.put(ProductDdbConstants.VALUE_NAME, AttributeValue.fromS(cmd.getName()));
    eav.put(ProductDdbConstants.VALUE_DESCRIPTION, nullableString(cmd.getDescription()));
    eav.put(ProductDdbConstants.VALUE_PRICE, AttributeValue.fromN(cmd.getPrice().toPlainString()));
    eav.put(
        ProductDdbConstants.VALUE_CATEGORIES,
        nullableString(cmd.getCategories() == null ? null : cmd.getCategories().getCode()));
    eav.put(ProductDdbConstants.VALUE_STATUS, AttributeValue.fromS(cmd.getStatus()));
    eav.put(ProductDdbConstants.VALUE_COVER_IMAGE_KEY, nullableString(cmd.getCoverImageKey()));
    eav.put(ProductDdbConstants.VALUE_IMAGE_KEY_LIST, toStringList(cmd.getImageKeyList()));
    eav.put(
        ProductDdbConstants.VALUE_CERTIFICATE_KEY_LIST,
        toStringList(cmd.getCertificateKeyList()));
    eav.put(ProductDdbConstants.VALUE_CERT_VISIBILITY, AttributeValue.fromBool(cmd.isCertVisibility()));
    eav.put(ProductDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    eav.put(
        ProductDdbConstants.VALUE_STATUS_CREATED_AT,
        AttributeValue.fromS(cmd.getStatus() + "#" + now.toEpochMilli()));
    eav.put(ProductDdbConstants.VALUE_NULL, AttributeValue.builder().nul(true).build());

    return Update.builder()
        .tableName(productTable)
        .key(Map.of(ProductDdbConstants.FIELD_ID, AttributeValue.fromS(cmd.getId())))
        .updateExpression(ProductDdbConstants.UPDATE_SET_TXN_PRODUCT_FIELDS)
        .conditionExpression(ProductDdbConstants.CONDITION_TXN_EXISTS_ID_AND_MATCH_USER_SUB)
        .expressionAttributeNames(ean)
        .expressionAttributeValues(eav)
        .build();
  }

  public static Update buildUpdateInventory(String inventoryTable, UpdateTxnCommand cmd, Instant now) {
    Map<String, String> ean = Map.of(
        ProductDdbConstants.NAME_PRODUCT_ID, ProductDdbConstants.FIELD_PRODUCT_ID,
        ProductDdbConstants.NAME_AVAILABLE_QTY, ProductDdbConstants.FIELD_AVAILABLE_QTY,
        ProductDdbConstants.NAME_RESERVED_QTY, ProductDdbConstants.FIELD_RESERVED_QTY,
        ProductDdbConstants.NAME_TOTAL_QTY, ProductDdbConstants.FIELD_TOTAL_QTY,
        ProductDdbConstants.NAME_UPDATED_AT, ProductDdbConstants.FIELD_UPDATED_AT);

    Map<String, AttributeValue> eav = Map.of(
        ProductDdbConstants.VALUE_QUANTITY, AttributeValue.fromN(Long.toString(cmd.getQuantity())),
        ProductDdbConstants.VALUE_ZERO, AttributeValue.fromN("0"),
        ProductDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    return Update.builder()
        .tableName(inventoryTable)
        .key(Map.of(ProductDdbConstants.FIELD_PRODUCT_ID, AttributeValue.fromS(cmd.getId())))
        .updateExpression(ProductDdbConstants.UPDATE_SET_TXN_INVENTORY_FIELDS)
        .conditionExpression(ProductDdbConstants.CONDITION_TXN_UPDATE_INVENTORY)
        .expressionAttributeNames(ean)
        .expressionAttributeValues(eav)
        .build();
  }

  public static Delete buildDeleteUniqueName(
      String productTable, String previousNormalizedName, String productId) {
    return Delete.builder()
        .tableName(productTable)
        .key(
            Map.of(
                ProductDdbConstants.FIELD_ID,
                AttributeValue.fromS(ProductDdbConstants.UNIQUE_PRODUCT_NAME_PREFIX + previousNormalizedName)))
        .conditionExpression(ProductDdbConstants.CONDITION_TXN_DELETE_UNIQUE_NAME)
        .expressionAttributeNames(
            Map.of(
                ProductDdbConstants.NAME_ID, ProductDdbConstants.FIELD_ID,
                ProductDdbConstants.NAME_PRODUCT_ID, ProductDdbConstants.FIELD_PRODUCT_ID))
        .expressionAttributeValues(
            Map.of(ProductDdbConstants.VALUE_PRODUCT_ID, AttributeValue.fromS(productId)))
        .build();
  }

  public static String normalizeName(String name) {
    if (name == null) {
      return "";
    }
    return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }

  public static <T> List<T> safeList(List<T> values) {
    return values == null ? List.of() : List.copyOf(values);
  }

  private static void putNullableString(
      Map<String, AttributeValue> item, String key, String value) {
    item.put(key, nullableString(value));
  }

  private static AttributeValue nullableString(String value) {
    if (value == null || value.isBlank()) {
      return AttributeValue.builder().nul(true).build();
    }
    return AttributeValue.fromS(value);
  }

  private static void putStringList(
      Map<String, AttributeValue> item, String key, List<String> values) {
    item.put(key, toStringList(values));
  }

  private static AttributeValue toStringList(List<String> values) {
    List<AttributeValue> items = new ArrayList<>();
    if (values != null) {
      for (String value : values) {
        if (value == null || value.isBlank()) {
          continue;
        }
        items.add(AttributeValue.fromS(value));
      }
    }
    return AttributeValue.fromL(items);
  }

  private static String statusCreatedAt(ProductStatus status, Instant now) {
    return status.getCode() + "#" + now.toEpochMilli();
  }
}
