package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.infra.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.constants.ProductDdbSchema;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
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

  private ProductTxnRequestMapper() {
  }

  public static Put buildCreateProductPut(
      String productTable,
      CreateTxnCommand command,
      String productId,
      Instant now,
      ProductStatus status
  ) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(ProductDdbSchema.FIELD_ID, AttributeValue.fromS(productId));
    item.put(ProductDdbSchema.FIELD_USER_SUB, AttributeValue.fromS(command.getUserSub()));
    item.put(ProductDdbSchema.FIELD_OWNER_NICKNAME, AttributeValue.fromS(command.getOwnerNickname()));
    item.put(ProductDdbSchema.FIELD_NAME, AttributeValue.fromS(command.getName()));
    putNullableString(item, ProductDdbSchema.FIELD_DESCRIPTION, command.getDescription());
    item.put(ProductDdbSchema.FIELD_PRICE, AttributeValue.fromN(command.getPrice().toPlainString()));
    putNullableString(
        item,
        ProductDdbSchema.FIELD_CATEGORIES,
        command.getCategory() == null ? null : command.getCategory().getCode());
    putNullableString(
        item,
        ProductDdbSchema.FIELD_COLOR,
        command.getColor() == null ? null : command.getColor().getCode());
    putNullableString(
        item,
        ProductDdbSchema.FIELD_SIZE,
        command.getSize() == null ? null : command.getSize().getCode());
    putProductTagList(item, ProductDdbSchema.FIELD_TAGS, command.getTags());
    item.put(ProductDdbSchema.FIELD_SEARCHABLE, AttributeValue.fromBool(command.isSearchable()));
    item.put(ProductDdbSchema.FIELD_SEARCH_BOOST_SCORE, nullableNumber(command.getSearchBoostScore()));
    item.put(ProductDdbSchema.FIELD_VIEW_COUNT, AttributeValue.fromN("0"));
    item.put(ProductDdbSchema.FIELD_STATUS, AttributeValue.fromS(status.getCode()));
    item.put(ProductDdbSchema.FIELD_STATUS_CREATED_AT, AttributeValue.fromS(statusCreatedAt(status, now)));
    item.put(ProductDdbSchema.FIELD_CERT_VISIBILITY, AttributeValue.fromBool(command.isCertVisibility()));
    item.put(ProductDdbSchema.FIELD_CREATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    item.put(ProductDdbSchema.FIELD_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    putNullableString(item, ProductDdbSchema.FIELD_COVER_IMAGE_KEY, command.getCoverImageKey());
    putStringList(item, ProductDdbSchema.FIELD_IMAGE_KEY_LIST, command.getImageKeyList());
    putStringList(item, ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST, command.getCertificateKeyList());
    item.put(ProductDdbSchema.FIELD_PREVIOUS_STATUS, AttributeValue.builder().nul(true).build());

    return Put.builder()
        .tableName(productTable)
        .item(item)
        .conditionExpression(ProductDdbExpressions.conditionAttributeNotExistsId())
        .expressionAttributeNames(namesOfProduct(ProductDdbSchema.FIELD_ID))
        .build();
  }

  public static Put buildCreateInventoryPut(
      String inventoryTable,
      String productId,
      Long quantity,
      Instant now
  ) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(ProductDdbSchema.FIELD_PRODUCT_ID, AttributeValue.fromS(productId));
    item.put(ProductDdbSchema.FIELD_AVAILABLE_QTY, AttributeValue.fromN(Long.toString(quantity)));
    item.put(ProductDdbSchema.FIELD_RESERVED_QTY, AttributeValue.fromN("0"));
    item.put(ProductDdbSchema.FIELD_TOTAL_QTY, AttributeValue.fromN(Long.toString(quantity)));
    item.put(ProductDdbSchema.FIELD_CREATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    item.put(ProductDdbSchema.FIELD_UPDATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    return Put.builder()
        .tableName(inventoryTable)
        .item(item)
        .conditionExpression(ProductDdbExpressions.conditionAttributeNotExistsProductId())
        .expressionAttributeNames(namesOfInventory(ProductDdbSchema.FIELD_PRODUCT_ID))
        .build();
  }

  public static Put buildCreateUniqueNamePut(
      String productTable,
      String productId,
      String name,
      Instant now
  ) {
    String uniqueId = ProductDdbSchema.UNIQUE_PRODUCT_NAME_PREFIX + normalizeName(name);

    Map<String, AttributeValue> item = new HashMap<>();
    item.put(ProductDdbSchema.FIELD_ID, AttributeValue.fromS(uniqueId));
    item.put(ProductDdbSchema.FIELD_PRODUCT_ID, AttributeValue.fromS(productId));
    item.put(ProductDdbSchema.FIELD_NAME, AttributeValue.fromS(name));
    item.put(ProductDdbSchema.FIELD_CREATED_AT, AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    return Put.builder()
        .tableName(productTable)
        .item(item)
        .conditionExpression(ProductDdbExpressions.conditionAttributeNotExistsId())
        .expressionAttributeNames(namesOfProduct(ProductDdbSchema.FIELD_ID))
        .build();
  }

  public static Update buildUpdateProduct(
      String productTable,
      PatchTxnCommand command,
      Instant now
  ) {
    Map<String, String> names =
        namesOfProduct(
            ProductDdbSchema.FIELD_ID,
            ProductDdbSchema.FIELD_USER_SUB,
            ProductDdbSchema.FIELD_NAME,
            ProductDdbSchema.FIELD_DESCRIPTION,
            ProductDdbSchema.FIELD_PRICE,
            ProductDdbSchema.FIELD_CATEGORIES,
            ProductDdbSchema.FIELD_COLOR,
            ProductDdbSchema.FIELD_SIZE,
            ProductDdbSchema.FIELD_TAGS,
            ProductDdbSchema.FIELD_SEARCHABLE,
            ProductDdbSchema.FIELD_STATUS,
            ProductDdbSchema.FIELD_COVER_IMAGE_KEY,
            ProductDdbSchema.FIELD_IMAGE_KEY_LIST,
            ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST,
            ProductDdbSchema.FIELD_CERT_VISIBILITY,
            ProductDdbSchema.FIELD_UPDATED_AT,
            ProductDdbSchema.FIELD_STATUS_CREATED_AT,
            ProductDdbSchema.FIELD_PREVIOUS_STATUS);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(ProductDdbExpressions.valueUserSub(), AttributeValue.fromS(command.getUserSub()));
    values.put(ProductDdbExpressions.valueName(), AttributeValue.fromS(command.getName()));
    values.put(ProductDdbExpressions.valueDescription(), nullableString(command.getDescription()));
    values.put(ProductDdbExpressions.valuePrice(), AttributeValue.fromN(command.getPrice().toPlainString()));
    values.put(
        ProductDdbExpressions.valueCategories(),
        nullableString(command.getCategory() == null ? null : command.getCategory().getCode()));
    values.put(
        ProductDdbExpressions.valueColor(),
        nullableString(command.getColor() == null ? null : command.getColor().getCode()));
    values.put(
        ProductDdbExpressions.valueSize(),
        nullableString(command.getSize() == null ? null : command.getSize().getCode()));
    values.put(ProductDdbExpressions.valueTags(), toProductTagList(command.getTags()));
    values.put(ProductDdbExpressions.valueSearchable(), AttributeValue.fromBool(command.isSearchable()));
    values.put(ProductDdbExpressions.valueStatus(), AttributeValue.fromS(command.getStatus()));
    values.put(ProductDdbExpressions.valueCoverImageKey(), nullableString(command.getCoverImageKey()));
    values.put(ProductDdbExpressions.valueImageKeyList(), toStringList(command.getImageKeyList()));
    values.put(ProductDdbExpressions.valueCertificateKeyList(), toStringList(command.getCertificateKeyList()));
    values.put(ProductDdbExpressions.valueCertVisibility(), AttributeValue.fromBool(command.isCertVisibility()));
    values.put(ProductDdbExpressions.valueUpdatedAt(), AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(
        ProductDdbExpressions.valueStatusCreatedAt(),
        AttributeValue.fromS(command.getStatus() + "#" + now.toEpochMilli()));
    values.put(ProductDdbExpressions.valueNull(), AttributeValue.builder().nul(true).build());

    return Update.builder()
        .tableName(productTable)
        .key(Map.of(ProductDdbSchema.FIELD_ID, AttributeValue.fromS(command.getId())))
        .updateExpression(ProductDdbExpressions.updateSetTxnProductFields())
        .conditionExpression(ProductDdbExpressions.conditionExistsIdAndMatchUserSub())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildUpdateInventory(
      String inventoryTable,
      PatchTxnCommand command,
      Instant now
  ) {
    Map<String, String> names =
        namesOfInventory(
            ProductDdbSchema.FIELD_PRODUCT_ID,
            ProductDdbSchema.FIELD_AVAILABLE_QTY,
            ProductDdbSchema.FIELD_RESERVED_QTY,
            ProductDdbSchema.FIELD_TOTAL_QTY,
            ProductDdbSchema.FIELD_UPDATED_AT);

    Map<String, AttributeValue> values =
        Map.of(
            ProductDdbExpressions.valueQuantity(),
            AttributeValue.fromN(Long.toString(command.getQuantity())),
            ProductDdbExpressions.valueZero(),
            AttributeValue.fromN("0"),
            ProductDdbExpressions.valueUpdatedAt(),
            AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    return Update.builder()
        .tableName(inventoryTable)
        .key(Map.of(ProductDdbSchema.FIELD_PRODUCT_ID, AttributeValue.fromS(command.getId())))
        .updateExpression(ProductDdbExpressions.updateSetTxnInventoryFields())
        .conditionExpression(ProductDdbExpressions.conditionTxnUpdateInventory())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();
  }

  public static Delete buildDeleteUniqueName(
      String productTable,
      String previousNormalizedName,
      String productId
  ) {
    return Delete.builder()
        .tableName(productTable)
        .key(
            Map.of(
                ProductDdbSchema.FIELD_ID,
                AttributeValue.fromS(ProductDdbSchema.UNIQUE_PRODUCT_NAME_PREFIX + previousNormalizedName)))
        .conditionExpression(ProductDdbExpressions.conditionExistsIdAndMatchProductId())
        .expressionAttributeNames(
            namesOfProduct(ProductDdbSchema.FIELD_ID, ProductDdbSchema.FIELD_PRODUCT_ID))
        .expressionAttributeValues(
            Map.of(ProductDdbExpressions.valueProductId(), AttributeValue.fromS(productId)))
        .build();
  }

  public static Update buildUpdateProductStatus(
      String tableName,
      ApproveRejectProductCommand command,
      ProductStatus status,
      Instant now
  ) {
    Map<String, AttributeValue> key =
        Map.of(
            ProductDdbSchema.FIELD_ID,
            AttributeValue.builder()
                .s(command.getId())
                .build());

    Map<String, String> expressionAttributeNames =
        Map.of(
            "#status",
            ProductDdbSchema.FIELD_STATUS,
            "#updatedAt",
            ProductDdbSchema.FIELD_UPDATED_AT);

    Map<String, AttributeValue> expressionAttributeValues =
        Map.of(
            ":status",
            AttributeValue.builder()
                .s(status.getCode())
                .build(),
            ":reviewPending",
            AttributeValue.builder()
                .s(ProductStatus.REVIEW_PENDING.getCode())
                .build(),
            ":updatedAt",
            AttributeValue.builder()
                .s(now.toString())
                .build());

    return Update.builder()
        .tableName(tableName)
        .key(key)
        .updateExpression(
            "SET #status = :status, #updatedAt = :updatedAt")
        .conditionExpression(
            "attribute_exists(id) AND #status = :reviewPending")
        .expressionAttributeNames(expressionAttributeNames)
        .expressionAttributeValues(expressionAttributeValues)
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
      Map<String, AttributeValue> item,
      String key,
      String value
  ) {
    item.put(key, nullableString(value));
  }

  private static AttributeValue nullableString(String value) {
    if (value == null || value.isBlank()) {
      return AttributeValue.builder().nul(true).build();
    }
    return AttributeValue.fromS(value);
  }

  private static AttributeValue nullableNumber(Long value) {
    if (value == null) {
      return AttributeValue.builder().nul(true).build();
    }
    return AttributeValue.fromN(Long.toString(value));
  }

  private static void putStringList(
      Map<String, AttributeValue> item,
      String key,
      List<String> values
  ) {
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

  private static AttributeValue toProductTagList(List<CatalogTag> values) {
    List<AttributeValue> items = new ArrayList<>();
    if (values != null) {
      for (CatalogTag value : values) {
        if (value != null) {
          items.add(AttributeValue.fromS(value.getCode()));
        }
      }
    }
    return AttributeValue.fromL(items);
  }

  private static void putProductTagList(
      Map<String, AttributeValue> item,
      String key,
      List<CatalogTag> values
  ) {
    item.put(key, toProductTagList(values));
  }

  private static String statusCreatedAt(ProductStatus status, Instant now) {
    return status.getCode() + "#" + now.toEpochMilli();
  }

  private static Map<String, String> namesOfProduct(String... fields) {
    return filterNames(ProductDdbExpressions.namesForProductFields(), fields);
  }

  private static Map<String, String> namesOfInventory(String... fields) {
    return filterNames(ProductDdbExpressions.namesForInventoryFields(), fields);
  }

  private static Map<String, String> filterNames(
      Map<String, String> source,
      String... fields
  ) {
    java.util.Set<String> targets = java.util.Set.of(fields);
    Map<String, String> names = new java.util.LinkedHashMap<>();
    for (Map.Entry<String, String> entry : source.entrySet()) {
      if (targets.contains(entry.getValue())) {
        names.put(entry.getKey(), entry.getValue());
      }
    }
    return names;
  }
}
