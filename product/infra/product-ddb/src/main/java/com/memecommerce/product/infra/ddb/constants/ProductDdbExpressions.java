package com.memecommerce.product.infra.ddb.constants;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ProductDdbExpressions {

  private ProductDdbExpressions() {}

  public static String conditionAttributeNotExistsPk() {
    return "attribute_not_exists(" + ProductDdbTokens.NAME_PK + ")";
  }

  public static String conditionAttributeNotExistsId() {
    return "attribute_not_exists(" + ProductDdbTokens.NAME_ID + ")";
  }

  public static String conditionAttributeNotExistsProductId() {
    return "attribute_not_exists(" + ProductDdbTokens.NAME_PRODUCT_ID + ")";
  }

  public static String conditionAttributeExistsId() {
    return "attribute_exists(" + ProductDdbTokens.NAME_ID + ")";
  }

  public static String conditionExistsIdAndMatchUserSub() {
    return "attribute_exists("
        + ProductDdbTokens.NAME_ID
        + ")"
        + " AND "
        + ProductDdbTokens.NAME_USER_SUB
        + " = "
        + ProductDdbTokens.VALUE_USER_SUB;
  }

  public static String conditionExistsIdAndMatchUserSubAndExpectedVer() {
    return "attribute_exists("
        + ProductDdbTokens.NAME_ID
        + ") AND "
        + ProductDdbTokens.NAME_USER_SUB
        + " = "
        + ProductDdbTokens.VALUE_USER_SUB
        + " AND "
        + ProductDdbTokens.NAME_VER
        + " = "
        + ProductDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionExistsOwnerStatusAndVer() {
    return "attribute_exists("
        + ProductDdbTokens.NAME_ID
        + ")"
        + " AND "
        + ProductDdbTokens.NAME_USER_SUB
        + " = "
        + ProductDdbTokens.VALUE_USER_SUB
        + " AND "
        + ProductDdbTokens.NAME_STATUS
        + " = "
        + ProductDdbTokens.VALUE_EXPECTED_STATUS
        + " AND "
        + ProductDdbTokens.NAME_VER
        + " = "
        + ProductDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionExistsIdAndMatchProductId() {
    return "attribute_exists("
        + ProductDdbTokens.NAME_ID
        + ")"
        + " AND "
        + ProductDdbTokens.NAME_PRODUCT_ID
        + " = "
        + ProductDdbTokens.VALUE_PRODUCT_ID;
  }

  public static String conditionNameEquals() {
    return ProductDdbTokens.NAME_NAME + " = " + ProductDdbTokens.VALUE_NAME;
  }

  public static String conditionTxnUpdateInventory() {
    return "attribute_exists("
        + ProductDdbTokens.NAME_ID
        + ")"
        + " AND if_not_exists("
        + ProductDdbTokens.NAME_RESERVED_QTY
        + ", "
        + ProductDdbTokens.VALUE_ZERO
        + ") <= "
        + ProductDdbTokens.VALUE_QUANTITY;
  }

  public static String updateSetStatus() {
    return "SET " + ProductDdbTokens.NAME_STATUS + " = " + ProductDdbTokens.VALUE_STATUS;
  }

  public static String updateSetProductFields() {
    return "SET "
        + ProductDdbTokens.NAME_NAME
        + " = "
        + ProductDdbTokens.VALUE_NAME
        + ", "
        + ProductDdbTokens.NAME_DESCRIPTION
        + " = "
        + ProductDdbTokens.VALUE_DESCRIPTION
        + ", "
        + ProductDdbTokens.NAME_PRICE
        + " = "
        + ProductDdbTokens.VALUE_PRICE
        + ", "
        + ProductDdbTokens.NAME_CATEGORIES
        + " = "
        + ProductDdbTokens.VALUE_CATEGORIES
        + ", "
        + ProductDdbTokens.NAME_COLOR
        + " = "
        + ProductDdbTokens.VALUE_COLOR
        + ", "
        + ProductDdbTokens.NAME_SIZE
        + " = "
        + ProductDdbTokens.VALUE_SIZE
        + ", "
        + ProductDdbTokens.NAME_TAGS
        + " = "
        + ProductDdbTokens.VALUE_TAGS
        + ", "
        + ProductDdbTokens.NAME_STATUS
        + " = "
        + ProductDdbTokens.VALUE_STATUS
        + ", "
        + ProductDdbTokens.NAME_COVER_IMAGE_KEY
        + " = "
        + ProductDdbTokens.VALUE_COVER_IMAGE_KEY
        + ", "
        + ProductDdbTokens.NAME_THUMBNAIL_PRODUCT_IMAGE_KEY
        + " = "
        + ProductDdbTokens.VALUE_THUMBNAIL_PRODUCT_IMAGE_KEY
        + ", "
        + ProductDdbTokens.NAME_IMAGE_KEY_LIST
        + " = "
        + ProductDdbTokens.VALUE_IMAGE_KEY_LIST
        + ", "
        + ProductDdbTokens.NAME_CERTIFICATE_KEY_LIST
        + " = "
        + ProductDdbTokens.VALUE_CERTIFICATE_KEY_LIST
        + ", "
        + ProductDdbTokens.NAME_CERT_VISIBILITY
        + " = "
        + ProductDdbTokens.VALUE_CERT_VISIBILITY
        + ", "
        + ProductDdbTokens.NAME_UPDATED_AT
        + " = "
        + ProductDdbTokens.VALUE_UPDATED_AT
        + ", "
        + ProductDdbTokens.NAME_STATUS_CREATED_AT
        + " = "
        + ProductDdbTokens.VALUE_STATUS_CREATED_AT;
  }

  public static String updateSetStatusWithTimestamps() {
    return "SET "
        + ProductDdbTokens.NAME_STATUS
        + " = "
        + ProductDdbTokens.VALUE_STATUS
        + ", "
        + ProductDdbTokens.NAME_UPDATED_AT
        + " = "
        + ProductDdbTokens.VALUE_UPDATED_AT
        + ", "
        + ProductDdbTokens.NAME_STATUS_CREATED_AT
        + " = "
        + ProductDdbTokens.VALUE_STATUS_CREATED_AT;
  }

  public static String updateSoftDelete() {
    return "SET "
        + ProductDdbTokens.NAME_PREVIOUS_STATUS
        + " = "
        + ProductDdbTokens.VALUE_PREVIOUS_STATUS
        + ", "
        + ProductDdbTokens.NAME_STATUS
        + " = "
        + ProductDdbTokens.VALUE_STATUS
        + ", "
        + ProductDdbTokens.NAME_UPDATED_AT
        + " = "
        + ProductDdbTokens.VALUE_UPDATED_AT
        + ", "
        + ProductDdbTokens.NAME_STATUS_CREATED_AT
        + " = "
        + ProductDdbTokens.VALUE_STATUS_CREATED_AT
        + ", "
        + ProductDdbTokens.NAME_VER
        + " = "
        + ProductDdbTokens.NAME_VER
        + " + "
        + ProductDdbTokens.VALUE_ONE;
  }

  public static String updateRestore() {
    return "SET "
        + ProductDdbTokens.NAME_STATUS
        + " = "
        + ProductDdbTokens.VALUE_STATUS
        + ", "
        + ProductDdbTokens.NAME_UPDATED_AT
        + " = "
        + ProductDdbTokens.VALUE_UPDATED_AT
        + ", "
        + ProductDdbTokens.NAME_STATUS_CREATED_AT
        + " = "
        + ProductDdbTokens.VALUE_STATUS_CREATED_AT
        + ", "
        + ProductDdbTokens.NAME_VER
        + " = "
        + ProductDdbTokens.NAME_VER
        + " + "
        + ProductDdbTokens.VALUE_ONE
        + " REMOVE "
        + ProductDdbTokens.NAME_PREVIOUS_STATUS;
  }

  public static String updatePatchTags() {
    return "SET "
        + ProductDdbTokens.NAME_TAGS
        + " = "
        + ProductDdbTokens.VALUE_TAGS
        + ", "
        + ProductDdbTokens.NAME_UPDATED_AT
        + " = "
        + ProductDdbTokens.VALUE_UPDATED_AT
        + ", "
        + ProductDdbTokens.NAME_VER
        + " = "
        + ProductDdbTokens.NAME_VER
        + " + "
        + ProductDdbTokens.VALUE_ONE;
  }

  public static String updateCreateProductSummary(boolean hasStatusCount) {
    String expression =
        "SET "
            + ProductDdbTokens.NAME_USER_SUB
            + " = if_not_exists("
            + ProductDdbTokens.NAME_USER_SUB
            + ", "
            + ProductDdbTokens.VALUE_USER_SUB
            + "), "
            + ProductDdbTokens.NAME_CREATED_AT
            + " = if_not_exists("
            + ProductDdbTokens.NAME_CREATED_AT
            + ", "
            + ProductDdbTokens.VALUE_CREATED_AT
            + "), "
            + ProductDdbTokens.NAME_UPDATED_AT
            + " = "
            + ProductDdbTokens.VALUE_UPDATED_AT
            + " "
            + "ADD "
            + ProductDdbTokens.NAME_TOTAL_COUNT
            + " "
            + ProductDdbTokens.VALUE_ONE;

    if (hasStatusCount) {
      expression += ", " + ProductDdbTokens.NAME_STATUS_COUNT + " " + ProductDdbTokens.VALUE_ONE;
    }
    return expression;
  }

  public static String updateTouchProductSummary() {
    return "SET " + ProductDdbTokens.NAME_UPDATED_AT + " = " + ProductDdbTokens.VALUE_UPDATED_AT;
  }

  public static String updateProductSummaryStatusTransition(
      boolean hasFromStatus, boolean hasToStatus) {
    String expression = updateTouchProductSummary();

    if (hasFromStatus) {
      expression +=
          ", "
              + ProductDdbTokens.NAME_FROM_STATUS_COUNT
              + " = if_not_exists("
              + ProductDdbTokens.NAME_FROM_STATUS_COUNT
              + ", "
              + ProductDdbTokens.VALUE_ZERO
              + ") - "
              + ProductDdbTokens.VALUE_ONE;
    }

    if (hasToStatus) {
      expression +=
          ", "
              + ProductDdbTokens.NAME_TO_STATUS_COUNT
              + " = if_not_exists("
              + ProductDdbTokens.NAME_TO_STATUS_COUNT
              + ", "
              + ProductDdbTokens.VALUE_ZERO
              + ") + "
              + ProductDdbTokens.VALUE_ONE;
    }

    return expression;
  }

  public static String updateSetTxnProductFields() {
    return "SET "
        + ProductDdbTokens.NAME_NAME
        + " = "
        + ProductDdbTokens.VALUE_NAME
        + ", "
        + ProductDdbTokens.NAME_DESCRIPTION
        + " = "
        + ProductDdbTokens.VALUE_DESCRIPTION
        + ", "
        + ProductDdbTokens.NAME_PRICE
        + " = "
        + ProductDdbTokens.VALUE_PRICE
        + ", "
        + ProductDdbTokens.NAME_CATEGORIES
        + " = "
        + ProductDdbTokens.VALUE_CATEGORIES
        + ", "
        + ProductDdbTokens.NAME_COLOR
        + " = "
        + ProductDdbTokens.VALUE_COLOR
        + ", "
        + ProductDdbTokens.NAME_SIZE
        + " = "
        + ProductDdbTokens.VALUE_SIZE
        + ", "
        + ProductDdbTokens.NAME_TAGS
        + " = "
        + ProductDdbTokens.VALUE_TAGS
        + ", "
        + ProductDdbTokens.NAME_STATUS
        + " = "
        + ProductDdbTokens.VALUE_STATUS
        + ", "
        + ProductDdbTokens.NAME_COVER_IMAGE_KEY
        + " = "
        + ProductDdbTokens.VALUE_COVER_IMAGE_KEY
        + ", "
        + ProductDdbTokens.NAME_THUMBNAIL_PRODUCT_IMAGE_KEY
        + " = "
        + ProductDdbTokens.VALUE_THUMBNAIL_PRODUCT_IMAGE_KEY
        + ", "
        + ProductDdbTokens.NAME_IMAGE_KEY_LIST
        + " = "
        + ProductDdbTokens.VALUE_IMAGE_KEY_LIST
        + ", "
        + ProductDdbTokens.NAME_CERTIFICATE_KEY_LIST
        + " = "
        + ProductDdbTokens.VALUE_CERTIFICATE_KEY_LIST
        + ", "
        + ProductDdbTokens.NAME_CERT_VISIBILITY
        + " = "
        + ProductDdbTokens.VALUE_CERT_VISIBILITY
        + ", "
        + ProductDdbTokens.NAME_UPDATED_AT
        + " = "
        + ProductDdbTokens.VALUE_UPDATED_AT
        + ", "
        + ProductDdbTokens.NAME_STATUS_CREATED_AT
        + " = "
        + ProductDdbTokens.VALUE_STATUS_CREATED_AT
        + ", "
        + ProductDdbTokens.NAME_PREVIOUS_STATUS
        + " = "
        + ProductDdbTokens.VALUE_NULL
        + ProductDdbTokens.VALUE_SALE_START_AT
        + ", "
        + ProductDdbTokens.NAME_SALE_END_AT
        + " = "
        + ProductDdbTokens.VALUE_SALE_END_AT
        + ", "
        + ProductDdbTokens.NAME_VER
        + " = "
        + ProductDdbTokens.NAME_VER
        + " + "
        + ProductDdbTokens.VALUE_ONE;
  }

  public static String updateSetTxnInventoryFields() {
    return "SET "
        + ProductDdbTokens.NAME_AVAILABLE_QTY
        + " = "
        + ProductDdbTokens.VALUE_QUANTITY
        + " - if_not_exists("
        + ProductDdbTokens.NAME_RESERVED_QTY
        + ", "
        + ProductDdbTokens.VALUE_ZERO
        + ")"
        + ", "
        + ProductDdbTokens.NAME_TOTAL_QTY
        + " = "
        + ProductDdbTokens.VALUE_QUANTITY
        + ", "
        + ProductDdbTokens.NAME_UPDATED_AT
        + " = "
        + ProductDdbTokens.VALUE_UPDATED_AT;
  }

  public static Map<String, String> namesForProductFields() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(ProductDdbTokens.NAME_ID, ProductDdbSchema.FIELD_ID);
    names.put(ProductDdbTokens.NAME_PRODUCT_ID, ProductDdbSchema.FIELD_PRODUCT_ID);
    names.put(ProductDdbTokens.NAME_USER_SUB, ProductDdbSchema.FIELD_USER_SUB);
    names.put(ProductDdbTokens.NAME_NAME, ProductDdbSchema.FIELD_NAME);
    names.put(ProductDdbTokens.NAME_DESCRIPTION, ProductDdbSchema.FIELD_DESCRIPTION);
    names.put(ProductDdbTokens.NAME_PRICE, ProductDdbSchema.FIELD_PRICE);
    names.put(ProductDdbTokens.NAME_CATEGORIES, ProductDdbSchema.FIELD_CATEGORIES);
    names.put(ProductDdbTokens.NAME_COLOR, ProductDdbSchema.FIELD_COLOR);
    names.put(ProductDdbTokens.NAME_SIZE, ProductDdbSchema.FIELD_SIZE);
    names.put(ProductDdbTokens.NAME_TAGS, ProductDdbSchema.FIELD_TAGS);
    names.put(ProductDdbTokens.NAME_TOTAL_COUNT, ProductDdbSchema.FIELD_TOTAL_COUNT);
    names.put(ProductDdbTokens.NAME_STATUS, ProductDdbSchema.FIELD_STATUS);
    names.put(ProductDdbTokens.NAME_CREATED_AT, ProductDdbSchema.FIELD_CREATED_AT);
    names.put(ProductDdbTokens.NAME_UPDATED_AT, ProductDdbSchema.FIELD_UPDATED_AT);
    names.put(ProductDdbTokens.NAME_CERT_VISIBILITY, ProductDdbSchema.FIELD_CERT_VISIBILITY);
    names.put(ProductDdbTokens.NAME_COVER_IMAGE_KEY, ProductDdbSchema.FIELD_COVER_IMAGE_KEY);
    names.put(
        ProductDdbTokens.NAME_THUMBNAIL_PRODUCT_IMAGE_KEY,
        ProductDdbSchema.FIELD_THUMBNAIL_PRODUCT_IMAGE_KEY);
    names.put(ProductDdbTokens.NAME_IMAGE_KEY_LIST, ProductDdbSchema.FIELD_IMAGE_KEY_LIST);
    names.put(
        ProductDdbTokens.NAME_CERTIFICATE_KEY_LIST, ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST);
    names.put(ProductDdbTokens.NAME_STATUS_CREATED_AT, ProductDdbSchema.FIELD_STATUS_CREATED_AT);
    names.put(ProductDdbTokens.NAME_PREVIOUS_STATUS, ProductDdbSchema.FIELD_PREVIOUS_STATUS);
    names.put(ProductDdbTokens.NAME_VER, ProductDdbSchema.FIELD_VER);
    names.put(ProductDdbTokens.NAME_SALE_START_AT, ProductDdbSchema.FIELD_SALE_START_AT);
    names.put(ProductDdbTokens.NAME_SALE_END_AT, ProductDdbSchema.FIELD_SALE_END_AT);
    return names;
  }

  public static Map<String, String> namesForProductSummaryFields(String statusCountName) {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(ProductDdbTokens.NAME_USER_SUB, ProductDdbSchema.FIELD_USER_SUB);
    names.put(ProductDdbTokens.NAME_CREATED_AT, ProductDdbSchema.FIELD_CREATED_AT);
    names.put(ProductDdbTokens.NAME_UPDATED_AT, ProductDdbSchema.FIELD_UPDATED_AT);
    names.put(ProductDdbTokens.NAME_TOTAL_COUNT, ProductDdbSchema.FIELD_TOTAL_COUNT);
    if (statusCountName != null) {
      names.put(ProductDdbTokens.NAME_STATUS_COUNT, statusCountName);
    }
    return names;
  }

  public static Map<String, String> namesForProductSummaryTouch() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(ProductDdbTokens.NAME_UPDATED_AT, ProductDdbSchema.FIELD_UPDATED_AT);
    return names;
  }

  public static Map<String, String> namesForProductSummaryStatusTransition(
      String fromStatusCountName, String toStatusCountName) {
    Map<String, String> names = namesForProductSummaryTouch();
    if (fromStatusCountName != null) {
      names.put(ProductDdbTokens.NAME_FROM_STATUS_COUNT, fromStatusCountName);
    }
    if (toStatusCountName != null) {
      names.put(ProductDdbTokens.NAME_TO_STATUS_COUNT, toStatusCountName);
    }
    return names;
  }

  public static Map<String, String> namesForInventoryFields() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(ProductDdbTokens.NAME_ID, ProductDdbSchema.FIELD_ID);
    names.put(ProductDdbTokens.NAME_AVAILABLE_QTY, ProductDdbSchema.FIELD_AVAILABLE_QTY);
    names.put(ProductDdbTokens.NAME_RESERVED_QTY, ProductDdbSchema.FIELD_RESERVED_QTY);
    names.put(ProductDdbTokens.NAME_TOTAL_QTY, ProductDdbSchema.FIELD_TOTAL_QTY);
    names.put(ProductDdbTokens.NAME_UPDATED_AT, ProductDdbSchema.FIELD_UPDATED_AT);
    return names;
  }

  public static String updateProductStatus() {
    return "SET "
        + ProductDdbTokens.NAME_STATUS
        + " = "
        + ProductDdbTokens.VALUE_STATUS
        + ", "
        + ProductDdbTokens.NAME_UPDATED_AT
        + " = "
        + ProductDdbTokens.VALUE_UPDATED_AT
        + ", "
        + ProductDdbTokens.NAME_STATUS_CREATED_AT
        + " = "
        + ProductDdbTokens.VALUE_STATUS_CREATED_AT
        + ", "
        + ProductDdbTokens.NAME_VER
        + " = "
        + ProductDdbTokens.NAME_VER
        + " + "
        + ProductDdbTokens.VALUE_ONE;
  }

  public static String conditionReviewPendingAndExpectedVer() {
    return "attribute_exists("
        + ProductDdbTokens.NAME_ID
        + ") AND "
        + ProductDdbTokens.NAME_STATUS
        + " = "
        + ProductDdbTokens.VALUE_EXPECTED_STATUS
        + " AND "
        + ProductDdbTokens.NAME_VER
        + " = "
        + ProductDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionReviewPending() {
    return "attribute_exists("
        + ProductDdbTokens.NAME_ID
        + ") AND "
        + ProductDdbTokens.NAME_STATUS
        + " = "
        + ProductDdbTokens.VALUE_EXPECTED_STATUS;
  }

  public static Map<String, String> namesForProductStatusUpdate() {
    return Map.of(
        ProductDdbTokens.NAME_ID,
        ProductDdbSchema.FIELD_ID,
        ProductDdbTokens.NAME_STATUS,
        ProductDdbSchema.FIELD_STATUS,
        ProductDdbTokens.NAME_UPDATED_AT,
        ProductDdbSchema.FIELD_UPDATED_AT,
        ProductDdbTokens.NAME_STATUS_CREATED_AT,
        ProductDdbSchema.FIELD_STATUS_CREATED_AT,
        ProductDdbTokens.NAME_VER,
        ProductDdbSchema.FIELD_VER);
  }

  public static String nameOfProductField(String field) {
    for (Map.Entry<String, String> entry : namesForProductFields().entrySet()) {
      if (entry.getValue().equals(field)) {
        return entry.getKey();
      }
    }
    throw ProductCustomException.invalidArgument("Unsupported product field: " + field);
  }

  public static String conditionExistsIdAndExpectedVer() {
    return "attribute_exists("
        + ProductDdbTokens.NAME_ID
        + ") AND "
        + ProductDdbTokens.NAME_VER
        + " = "
        + ProductDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String valueName() {
    return ProductDdbTokens.VALUE_NAME;
  }

  public static String valueUserSub() {
    return ProductDdbTokens.VALUE_USER_SUB;
  }

  public static String valueDescription() {
    return ProductDdbTokens.VALUE_DESCRIPTION;
  }

  public static String valuePrice() {
    return ProductDdbTokens.VALUE_PRICE;
  }

  public static String valueCategories() {
    return ProductDdbTokens.VALUE_CATEGORIES;
  }

  public static String valueColor() {
    return ProductDdbTokens.VALUE_COLOR;
  }

  public static String valueSize() {
    return ProductDdbTokens.VALUE_SIZE;
  }

  public static String valueTags() {
    return ProductDdbTokens.VALUE_TAGS;
  }



  public static String valueStatus() {
    return ProductDdbTokens.VALUE_STATUS;
  }

  public static String valueCreatedAt() {
    return ProductDdbTokens.VALUE_CREATED_AT;
  }

  public static String valueUpdatedAt() {
    return ProductDdbTokens.VALUE_UPDATED_AT;
  }

  public static String valueCertVisibility() {
    return ProductDdbTokens.VALUE_CERT_VISIBILITY;
  }

  public static String valueCoverImageKey() {
    return ProductDdbTokens.VALUE_COVER_IMAGE_KEY;
  }

  public static String valueThumbnailProductImageKey() {
    return ProductDdbTokens.VALUE_THUMBNAIL_PRODUCT_IMAGE_KEY;
  }

  public static String valueImageKeyList() {
    return ProductDdbTokens.VALUE_IMAGE_KEY_LIST;
  }

  public static String valueCertificateKeyList() {
    return ProductDdbTokens.VALUE_CERTIFICATE_KEY_LIST;
  }

  public static String valueStatusCreatedAt() {
    return ProductDdbTokens.VALUE_STATUS_CREATED_AT;
  }

  public static String valuePreviousStatus() {
    return ProductDdbTokens.VALUE_PREVIOUS_STATUS;
  }

  public static String valueExpectedStatus() {
    return ProductDdbTokens.VALUE_EXPECTED_STATUS;
  }

  public static String valueExpectedVer() {
    return ProductDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String valueProductId() {
    return ProductDdbTokens.VALUE_PRODUCT_ID;
  }

  public static String valueQuantity() {
    return ProductDdbTokens.VALUE_QUANTITY;
  }

  public static String valueZero() {
    return ProductDdbTokens.VALUE_ZERO;
  }

  public static String valueOne() {
    return ProductDdbTokens.VALUE_ONE;
  }

  public static String valueNull() {
    return ProductDdbTokens.VALUE_NULL;
  }

  public static String valueSaleStartAt() {
    return ProductDdbTokens.VALUE_SALE_START_AT;
  }

  public static String valueSaleEndAt() {
    return ProductDdbTokens.VALUE_SALE_END_AT;
  }
}
