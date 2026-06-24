package com.memecommerce.product.infra.mapper;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.entity.ProductSummary;
import com.memecommerce.product.infra.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.constants.ProductDdbTokens;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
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
    item.put(ProductDdbSchema.FIELD_VER, AttributeValue.builder().n("1").build());
    item.put(ProductDdbSchema.FIELD_SALE_START_AT, AttributeValue.fromN(Long.toString(command.getSaleStartAt().toEpochMilli())));
    item.put(ProductDdbSchema.FIELD_SALE_END_AT, AttributeValue.fromN(Long.toString(command.getSaleEndAt().toEpochMilli())));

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
    item.put(ProductDdbSchema.FIELD_VER, AttributeValue.builder().n("1").build());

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

  public static Update buildCreateProductSummaryUpdate(
      String productTable,
      CreateTxnCommand command,
      Instant now
  ) {
    String statusCountName = statusCountAttributeName(command.getStatus());

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(ProductDdbTokens.VALUE_USER_SUB, AttributeValue.fromS(command.getUserSub()));
    values.put(
        ProductDdbTokens.VALUE_CREATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(
        ProductDdbTokens.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(ProductDdbTokens.VALUE_ZERO, AttributeValue.fromN("0"));
    values.put(ProductDdbTokens.VALUE_ONE, AttributeValue.fromN("1"));

    return Update.builder()
        .tableName(productTable)
        .key(Map.of(
            ProductDdbSchema.FIELD_ID,
            AttributeValue.fromS(ProductSummary.idOf(command.getUserSub()))))
        .updateExpression(ProductDdbExpressions.updateCreateProductSummary(
            statusCountName != null))
        .expressionAttributeNames(ProductDdbExpressions.namesForProductSummaryFields(
            statusCountName))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildTouchProductSummaryUpdate(
      String productTable,
      String userSub,
      Instant now
  ) {
    return Update.builder()
        .tableName(productTable)
        .key(Map.of(
            ProductDdbSchema.FIELD_ID,
            AttributeValue.fromS(ProductSummary.idOf(userSub))))
        .updateExpression(ProductDdbExpressions.updateTouchProductSummary())
        .expressionAttributeNames(ProductDdbExpressions.namesForProductSummaryTouch())
        .expressionAttributeValues(Map.of(
            ProductDdbTokens.VALUE_UPDATED_AT,
            AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
        .build();
  }

  public static Update buildProductSummaryStatusTransitionUpdate(
      String productTable,
      String userSub,
      ProductStatus fromStatus,
      ProductStatus toStatus,
      Instant now
  ) {
    if (fromStatus == toStatus) {
      return buildTouchProductSummaryUpdate(productTable, userSub, now);
    }

    String fromStatusCountName = statusCountAttributeName(fromStatus);
    String toStatusCountName = statusCountAttributeName(toStatus);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        ProductDdbTokens.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(ProductDdbTokens.VALUE_ZERO, AttributeValue.fromN("0"));
    values.put(ProductDdbTokens.VALUE_ONE, AttributeValue.fromN("1"));

    return Update.builder()
        .tableName(productTable)
        .key(Map.of(
            ProductDdbSchema.FIELD_ID,
            AttributeValue.fromS(ProductSummary.idOf(userSub))))
        .updateExpression(ProductDdbExpressions.updateProductSummaryStatusTransition(
            fromStatusCountName != null,
            toStatusCountName != null))
        .expressionAttributeNames(
            ProductDdbExpressions.namesForProductSummaryStatusTransition(
                fromStatusCountName,
                toStatusCountName))
        .expressionAttributeValues(values)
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
            ProductDdbSchema.FIELD_PREVIOUS_STATUS,
            ProductDdbSchema.FIELD_VER,
            ProductDdbSchema.FIELD_SALE_START_AT,
            ProductDdbSchema.FIELD_SALE_END_AT);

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
    values.put(ProductDdbExpressions.valueStatus(), AttributeValue.fromS(command.getStatus().getCode()));
    values.put(ProductDdbExpressions.valueCoverImageKey(), nullableString(command.getCoverImageKey()));
    values.put(ProductDdbExpressions.valueImageKeyList(), toStringList(command.getImageKeyList()));
    values.put(ProductDdbExpressions.valueCertificateKeyList(), toStringList(command.getCertificateKeyList()));
    values.put(ProductDdbExpressions.valueCertVisibility(), AttributeValue.fromBool(command.isCertVisibility()));
    values.put(ProductDdbExpressions.valueUpdatedAt(), AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(
        ProductDdbExpressions.valueStatusCreatedAt(),
        AttributeValue.fromS(statusCreatedAt(command.getStatus(), now)));
    values.put(ProductDdbExpressions.valueNull(), AttributeValue.builder().nul(true).build());
    values.put(
        ProductDdbExpressions.valueExpectedVer(),
        AttributeValue.fromN(Long.toString(command.getExpectedVer())));
    values.put(ProductDdbExpressions.valueOne(), AttributeValue.builder().n("1").build());
    values.put(
        ProductDdbExpressions.valueSaleStartAt(),
        AttributeValue.fromN(Long.toString(command.getSaleStartAt().toEpochMilli())));
    values.put(
        ProductDdbExpressions.valueSaleEndAt(),
        AttributeValue.fromN(Long.toString(command.getSaleEndAt().toEpochMilli())));

    return Update.builder()
        .tableName(productTable)
        .key(Map.of(ProductDdbSchema.FIELD_ID, AttributeValue.fromS(command.getId())))
        .updateExpression(ProductDdbExpressions.updateSetTxnProductFields())
        .conditionExpression(ProductDdbExpressions.conditionExistsIdAndMatchUserSubAndExpectedVer())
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
      String productTable, String previousNormalizedName, String productId) {
    return Delete.builder()
        .tableName(productTable)
        .key(Map.of(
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
      String productTable, ApproveRejectProductTxnCommand command,
      ProductStatus status, Instant now) {
    Map<String, AttributeValue> values = Map.of(
        ProductDdbExpressions.valueStatus(),
        AttributeValue.fromS(status.getCode()),
        ProductDdbExpressions.valueExpectedStatus(),
        AttributeValue.fromS(ProductStatus.REVIEW_PENDING.getCode()),
        ProductDdbExpressions.valueUpdatedAt(),
        AttributeValue.fromN(Long.toString(now.toEpochMilli())),
        ProductDdbExpressions.valueExpectedVer(),
        AttributeValue.fromN(Long.toString(command.getExpectedVer())),
        ProductDdbExpressions.valueOne(),
        AttributeValue.fromN("1"));

    return Update.builder()
        .tableName(productTable)
        .key(Map.of(ProductDdbSchema.FIELD_ID, AttributeValue.fromS(command.getId())))
        .updateExpression(ProductDdbExpressions.updateProductStatus())
        .conditionExpression(ProductDdbExpressions.conditionReviewPendingAndExpectedVer())
        .expressionAttributeNames(ProductDdbExpressions.namesForProductStatusUpdate())
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildSoftDeleteRestoreProductUpdate(
      String productTable, SoftDeleteRestoreProductTxnCommand command, Instant now) {
    // 1) Product PK 생성
    Map<String, AttributeValue> key =
        Map.of(
            ProductDdbSchema.FIELD_ID,
            AttributeValue.builder()
                .s(command.getId())
                .build());

    // 2) 삭제·복원 상태 변경에 사용되는 필드명 매핑
    Map<String, String> expressionAttributeNames = new HashMap<>();

    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_ID),
        ProductDdbSchema.FIELD_ID);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_USER_SUB),
        ProductDdbSchema.FIELD_USER_SUB);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_STATUS),
        ProductDdbSchema.FIELD_STATUS);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_UPDATED_AT),
        ProductDdbSchema.FIELD_UPDATED_AT);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(
            ProductDdbSchema.FIELD_STATUS_CREATED_AT),
        ProductDdbSchema.FIELD_STATUS_CREATED_AT);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_SEARCHABLE),
        ProductDdbSchema.FIELD_SEARCHABLE);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_VER),
        ProductDdbSchema.FIELD_VER);
    expressionAttributeNames.put(
        ProductDdbExpressions.nameOfProductField(
            ProductDdbSchema.FIELD_PREVIOUS_STATUS),
        ProductDdbSchema.FIELD_PREVIOUS_STATUS);

    // 3) 조건식과 상태 변경식에서 사용되는 값 매핑
    Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();

    expressionAttributeValues.put(
        ProductDdbExpressions.valueUserSub(),
        AttributeValue.builder()
            .s(command.getUserSub())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueExpectedStatus(),
        AttributeValue.builder()
            .s(command.getExpectedStatus().name())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueExpectedVer(),
        AttributeValue.builder()
            .n(Long.toString(command.getExpectedVer()))
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueStatus(),
        AttributeValue.builder()
            .s(command.getTargetStatus().name())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueUpdatedAt(),
        AttributeValue.builder()
            .s(now.toString())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueStatusCreatedAt(),
        AttributeValue.builder()
            .s(command.getStatusCreatedAt())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueSearchable(),
        AttributeValue.builder()
            .bool(command.isSearchable())
            .build());
    expressionAttributeValues.put(
        ProductDdbExpressions.valueOne(),
        AttributeValue.builder()
            .n("1")
            .build());

    // 4) 삭제·복원 요청에 따라 UpdateExpression 선택
    String updateExpression;

    if (command.isRestore()) {
      // 복원 시 이전 상태 필드를 제거하고,
      // Command의 targetStatus로 상품 상태를 복구
      updateExpression = ProductDdbExpressions.updateRestore();
    } else {
      // 삭제 시 현재 상태를 previousStatus로 보존
      expressionAttributeValues.put(
          ProductDdbExpressions.valuePreviousStatus(),
          AttributeValue.builder()
              .s(command.getPreviousStatus().name())
              .build());

      updateExpression = ProductDdbExpressions.updateSoftDelete();
    }

    // 5) 소유자·현재 상태·버전이 모두 일치할 때만 상품 상태 변경
    return Update.builder()
        .tableName(productTable)
        .key(key)
        .conditionExpression(
            ProductDdbExpressions.conditionExistsOwnerStatusAndVer())
        .updateExpression(updateExpression)
        .expressionAttributeNames(expressionAttributeNames)
        .expressionAttributeValues(expressionAttributeValues)
        .build();
  }

  public static Update buildUpdateProductTag(
      String productTable,
      PatchProductTagsTxnCommand command,
      Instant now
  ) {
    // 1) Product 태그 수정에 필요한 필드명 매핑
    Map<String, String> names =
        namesOfProduct(
            ProductDdbSchema.FIELD_ID,
            ProductDdbSchema.FIELD_TAGS,
            ProductDdbSchema.FIELD_UPDATED_AT,
            ProductDdbSchema.FIELD_VER);

    // 2) UpdateExpression과 ConditionExpression에서 사용할 값 매핑
    Map<String, AttributeValue> values =
        Map.of(
            ProductDdbExpressions.valueTags(),
            toProductTagList(command.getProductTags()),

            ProductDdbExpressions.valueUpdatedAt(),
            AttributeValue.fromN(Long.toString(now.toEpochMilli())),

            ProductDdbExpressions.valueExpectedVer(),
            AttributeValue.fromN(Long.toString(command.getExpectedVer())),

            ProductDdbExpressions.valueOne(),
            AttributeValue.fromN("1"));

    // 3) 상품이 존재하고 요청 버전이 현재 버전과 일치할 때만 태그 수정
    return Update.builder()
        .tableName(productTable)
        .key(
            Map.of(
                ProductDdbSchema.FIELD_ID,
                AttributeValue.fromS(command.getId())))
        .updateExpression(ProductDdbExpressions.updatePatchTags())
        .conditionExpression(
            ProductDdbExpressions.conditionExistsIdAndExpectedVer())
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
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

  private static String statusCountAttributeName(ProductStatus status) {
    if (status == null) {
      return null;
    }
    return switch (status) {
      case ON_SALE -> ProductDdbSchema.FIELD_ON_SALE_COUNT;
      case COMING_SOON -> ProductDdbSchema.FIELD_COMING_SOON_COUNT;
      case SOLD_OUT -> ProductDdbSchema.FIELD_SOLD_OUT_COUNT;
      case REVIEW_PENDING -> ProductDdbSchema.FIELD_REVIEW_PENDING_COUNT;
      case REJECTED -> ProductDdbSchema.FIELD_REJECTED_COUNT;
      case DELETED -> ProductDdbSchema.FIELD_DELETED_COUNT;
      case ACTIVE -> ProductDdbSchema.FIELD_ACTIVE_COUNT;
    };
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
