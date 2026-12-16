package com.memecommerce.commerce.catalog.infra.ddb.constants;

import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CommerceCatalogDdbExpressions {

  private CommerceCatalogDdbExpressions() {}

  public static String conditionAttributeNotExistsId() {
    return "attribute_not_exists(" + CommerceCatalogDdbTokens.NAME_ID + ")";
  }

  public static String conditionAttributeExistsId() {
    return "attribute_exists(" + CommerceCatalogDdbTokens.NAME_ID + ")";
  }

  public static String conditionExistsIdAndExpectedStatus() {
    return "attribute_exists("
        + CommerceCatalogDdbTokens.NAME_ID
        + ") AND "
        + CommerceCatalogDdbTokens.NAME_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_EXPECTED_STATUS;
  }

  public static String updateSetStatusWithoutVer() {
    return "SET "
        + CommerceCatalogDdbTokens.NAME_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_CATALOG_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CATALOG_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_SOURCE_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_SEARCHABLE
        + " = if_not_exists(" + CommerceCatalogDdbTokens.NAME_SEARCHABLE + ", "
        + CommerceCatalogDdbTokens.VALUE_SEARCHABLE + ")"
        + ", "
        + CommerceCatalogDdbTokens.NAME_UPDATED_AT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_UPDATED_AT;
  }

  public static String conditionExistsIdAndMatchSource() {
    return "attribute_exists("
        + CommerceCatalogDdbTokens.NAME_ID
        + ")"
        + " AND "
        + CommerceCatalogDdbTokens.NAME_SOURCE_ID
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_ID
        + " AND "
        + CommerceCatalogDdbTokens.NAME_SOURCE_TYPE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_TYPE;
  }

  public static String conditionExistsSourceAndNotStale() {
    return conditionExistsIdAndMatchSource()
        + " AND " + CommerceCatalogDdbTokens.NAME_STATUS + " <> :policyViolation"
        + " AND (attribute_not_exists("
        + CommerceCatalogDdbTokens.NAME_UPDATED_AT
        + ")"
        + " OR "
        + CommerceCatalogDdbTokens.NAME_UPDATED_AT
        + " < "
        + CommerceCatalogDdbTokens.VALUE_UPDATED_AT
        + ")";
  }

  public static String conditionExistsIdAndVer() {
    return "attribute_exists("
        + CommerceCatalogDdbTokens.NAME_ID
        + ")"
        + " AND "
        + CommerceCatalogDdbTokens.NAME_VER
        + " = "
        + CommerceCatalogDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionExistsSourceAndVer() {
    return "attribute_exists("
        + CommerceCatalogDdbTokens.NAME_ID
        + ")"
        + " AND "
        + CommerceCatalogDdbTokens.NAME_SOURCE_ID
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_ID
        + " AND "
        + CommerceCatalogDdbTokens.NAME_SOURCE_TYPE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_TYPE
        + " AND "
        + CommerceCatalogDdbTokens.NAME_VER
        + " = "
        + CommerceCatalogDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String conditionSearchableEquals() {
    return CommerceCatalogDdbTokens.NAME_SEARCHABLE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SEARCHABLE;
  }

  public static String conditionCatalogStatusEquals() {
    return CommerceCatalogDdbTokens.NAME_CATALOG_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CATALOG_STATUS;
  }

  public static String conditionSourceStatusEquals() {
    return CommerceCatalogDdbTokens.NAME_SOURCE_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_STATUS;
  }

  public static String conditionOwnerEmojiItemKeyEquals() {
    return CommerceCatalogDdbTokens.NAME_OWNER_EMOJI_ITEM_KEY
        + " = "
        + CommerceCatalogDdbTokens.VALUE_OWNER_EMOJI_ITEM_KEY;
  }

  public static String updateSetCatalogFields() {
    return "SET "
        + CommerceCatalogDdbTokens.NAME_SOURCE_ID
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_ID
        + ", "
        + CommerceCatalogDdbTokens.NAME_SOURCE_TYPE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_TYPE
        + ", "
        + CommerceCatalogDdbTokens.NAME_CATALOG_TYPE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CATALOG_TYPE
        + ", "
        + CommerceCatalogDdbTokens.NAME_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_CATALOG_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CATALOG_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_SOURCE_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_OWNER_SUB
        + " = "
        + CommerceCatalogDdbTokens.VALUE_OWNER_SUB
        + ", "
        + CommerceCatalogDdbTokens.NAME_NAME
        + " = "
        + CommerceCatalogDdbTokens.VALUE_NAME
        + ", "
        + CommerceCatalogDdbTokens.NAME_DESCRIPTION
        + " = "
        + CommerceCatalogDdbTokens.VALUE_DESCRIPTION
        + ", "
        + CommerceCatalogDdbTokens.NAME_CATEGORY
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CATEGORY
        + ", "
        + CommerceCatalogDdbTokens.NAME_COLOR
        + " = "
        + CommerceCatalogDdbTokens.VALUE_COLOR
        + ", "
        + CommerceCatalogDdbTokens.NAME_SIZE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SIZE
        + ", "
        + CommerceCatalogDdbTokens.NAME_CERTIFICATES_TO_STRING
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CERTIFICATES_TO_STRING
        + ", "
        + CommerceCatalogDdbTokens.NAME_CERT_VISIBILITY
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CERT_VISIBILITY
        + ", "
        + CommerceCatalogDdbTokens.NAME_THUMBNAIL_KEY
        + " = "
        + CommerceCatalogDdbTokens.VALUE_THUMBNAIL_KEY
        + ", "
        + CommerceCatalogDdbTokens.NAME_PRICE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_PRICE
        + ", "
        + CommerceCatalogDdbTokens.NAME_TAGS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_TAGS
        + ", "
        + CommerceCatalogDdbTokens.NAME_VIEW_COUNT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_VIEW_COUNT
        + ", "
        + CommerceCatalogDdbTokens.NAME_SEARCHABLE
        + " = if_not_exists(" + CommerceCatalogDdbTokens.NAME_SEARCHABLE + ", "
        + CommerceCatalogDdbTokens.VALUE_SEARCHABLE + ")"
        + ", "
        + CommerceCatalogDdbTokens.NAME_CREATED_AT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CREATED_AT
        + ", "
        + CommerceCatalogDdbTokens.NAME_UPDATED_AT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_UPDATED_AT
        + ", "
        + CommerceCatalogDdbTokens.NAME_SALE_START_AT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SALE_START_AT
        + ", "
        + CommerceCatalogDdbTokens.NAME_SALE_END_AT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SALE_END_AT;
  }

  public static String updatePatchCatalogFields() {
    return "SET "
        + CommerceCatalogDdbTokens.NAME_CATALOG_TYPE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CATALOG_TYPE
        + ", "
        + CommerceCatalogDdbTokens.NAME_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_CATALOG_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CATALOG_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_SOURCE_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_OWNER_SUB
        + " = "
        + CommerceCatalogDdbTokens.VALUE_OWNER_SUB
        + ", "
        + CommerceCatalogDdbTokens.NAME_OWNER_NICKNAME
        + " = "
        + CommerceCatalogDdbTokens.VALUE_OWNER_NICKNAME
        + ", "
        + CommerceCatalogDdbTokens.NAME_NAME
        + " = "
        + CommerceCatalogDdbTokens.VALUE_NAME
        + ", "
        + CommerceCatalogDdbTokens.NAME_SEARCH_NAME_KEY
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SEARCH_NAME_KEY
        + ", "
        + CommerceCatalogDdbTokens.NAME_DESCRIPTION
        + " = "
        + CommerceCatalogDdbTokens.VALUE_DESCRIPTION
        + ", "
        + CommerceCatalogDdbTokens.NAME_CATEGORY
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CATEGORY
        + ", "
        + CommerceCatalogDdbTokens.NAME_COLOR
        + " = "
        + CommerceCatalogDdbTokens.VALUE_COLOR
        + ", "
        + CommerceCatalogDdbTokens.NAME_SIZE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SIZE
        + ", "
        + CommerceCatalogDdbTokens.NAME_CERTIFICATES_TO_STRING
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CERTIFICATES_TO_STRING
        + ", "
        + CommerceCatalogDdbTokens.NAME_CERT_VISIBILITY
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CERT_VISIBILITY
        + ", "
        + CommerceCatalogDdbTokens.NAME_THUMBNAIL_KEY
        + " = "
        + CommerceCatalogDdbTokens.VALUE_THUMBNAIL_KEY
        + ", "
        + CommerceCatalogDdbTokens.NAME_IMAGE_KEY_LIST
        + " = "
        + CommerceCatalogDdbTokens.VALUE_IMAGE_KEY_LIST
        + ", "
        + CommerceCatalogDdbTokens.NAME_PRICE
        + " = "
        + CommerceCatalogDdbTokens.VALUE_PRICE
        + ", "
        + CommerceCatalogDdbTokens.NAME_TAGS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_TAGS
        + ", "
        + CommerceCatalogDdbTokens.NAME_SEARCHABLE
        + " = if_not_exists(" + CommerceCatalogDdbTokens.NAME_SEARCHABLE + ", "
        + CommerceCatalogDdbTokens.VALUE_SEARCHABLE + ")"
        + ", "
        + CommerceCatalogDdbTokens.NAME_UPDATED_AT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_UPDATED_AT
        + ", "
        + CommerceCatalogDdbTokens.NAME_SALE_START_AT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SALE_START_AT
        + ", "
        + CommerceCatalogDdbTokens.NAME_SALE_END_AT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SALE_END_AT
        + ", "
        + CommerceCatalogDdbTokens.NAME_VER
        + " = if_not_exists("
        + CommerceCatalogDdbTokens.NAME_VER
        + ", "
        + CommerceCatalogDdbTokens.VALUE_ZERO
        + ") + "
        + CommerceCatalogDdbTokens.VALUE_ONE;
  }

  public static String updateSetStatusFields() {
    return "SET "
        + CommerceCatalogDdbTokens.NAME_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_CATALOG_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_CATALOG_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_SOURCE_STATUS
        + " = "
        + CommerceCatalogDdbTokens.VALUE_SOURCE_STATUS
        + ", "
        + CommerceCatalogDdbTokens.NAME_SEARCHABLE
        + " = if_not_exists(" + CommerceCatalogDdbTokens.NAME_SEARCHABLE + ", "
        + CommerceCatalogDdbTokens.VALUE_SEARCHABLE + ")"
        + ", "
        + CommerceCatalogDdbTokens.NAME_UPDATED_AT
        + " = "
        + CommerceCatalogDdbTokens.VALUE_UPDATED_AT
        + ", "
        + CommerceCatalogDdbTokens.NAME_VER
        + " = if_not_exists("
        + CommerceCatalogDdbTokens.NAME_VER
        + ", "
        + CommerceCatalogDdbTokens.VALUE_ZERO
        + ") + "
        + CommerceCatalogDdbTokens.VALUE_ONE;
  }

  public static String updateIncrementViewCount() {
    return "SET "
        + CommerceCatalogDdbTokens.NAME_VIEW_COUNT
        + " = if_not_exists("
        + CommerceCatalogDdbTokens.NAME_VIEW_COUNT
        + ", "
        + CommerceCatalogDdbTokens.VALUE_ZERO
        + ") + "
        + CommerceCatalogDdbTokens.VALUE_ONE;
  }

  public static Map<String, String> namesForCatalogFields() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(CommerceCatalogDdbTokens.NAME_ID, CommerceCatalogDdbSchema.FIELD_ID);
    names.put(CommerceCatalogDdbTokens.NAME_SOURCE_ID, CommerceCatalogDdbSchema.FIELD_SOURCE_ID);
    names.put(
        CommerceCatalogDdbTokens.NAME_SOURCE_TYPE, CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE);
    names.put(
        CommerceCatalogDdbTokens.NAME_CATALOG_TYPE, CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE);
    names.put(CommerceCatalogDdbTokens.NAME_STATUS, CommerceCatalogDdbSchema.FIELD_STATUS);
    names.put(
        CommerceCatalogDdbTokens.NAME_CATALOG_STATUS,
        CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS);
    names.put(
        CommerceCatalogDdbTokens.NAME_SOURCE_STATUS, CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS);
    names.put(CommerceCatalogDdbTokens.NAME_OWNER_SUB, CommerceCatalogDdbSchema.FIELD_OWNER_SUB);
    names.put(
        CommerceCatalogDdbTokens.NAME_OWNER_NICKNAME,
        CommerceCatalogDdbSchema.FIELD_OWNER_NICKNAME);
    names.put(
        CommerceCatalogDdbTokens.NAME_OWNER_EMOJI_ITEM_KEY,
        CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY);
    names.put(CommerceCatalogDdbTokens.NAME_NAME, CommerceCatalogDdbSchema.FIELD_NAME);
    names.put(
        CommerceCatalogDdbTokens.NAME_SEARCH_NAME_KEY,
        CommerceCatalogDdbSchema.FIELD_SEARCH_NAME_KEY);
    names.put(
        CommerceCatalogDdbTokens.NAME_DESCRIPTION, CommerceCatalogDdbSchema.FIELD_DESCRIPTION);
    names.put(CommerceCatalogDdbTokens.NAME_CATEGORY, CommerceCatalogDdbSchema.FIELD_CATEGORY);
    names.put(CommerceCatalogDdbTokens.NAME_COLOR, CommerceCatalogDdbSchema.FIELD_COLOR);
    names.put(CommerceCatalogDdbTokens.NAME_SIZE, CommerceCatalogDdbSchema.FIELD_SIZE);
    names.put(
        CommerceCatalogDdbTokens.NAME_CERTIFICATES_TO_STRING,
        CommerceCatalogDdbSchema.FIELD_CERTIFICATES_TO_STRING);
    names.put(
        CommerceCatalogDdbTokens.NAME_CERT_VISIBILITY,
        CommerceCatalogDdbSchema.FIELD_CERT_VISIBILITY);
    names.put(
        CommerceCatalogDdbTokens.NAME_THUMBNAIL_KEY,
        CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY);
    names.put(
        CommerceCatalogDdbTokens.NAME_IMAGE_KEY_LIST,
        CommerceCatalogDdbSchema.FIELD_IMAGE_KEY_LIST);
    names.put(CommerceCatalogDdbTokens.NAME_PRICE, CommerceCatalogDdbSchema.FIELD_PRICE);
    names.put(CommerceCatalogDdbTokens.NAME_TAGS, CommerceCatalogDdbSchema.FIELD_TAGS);
    names.put(CommerceCatalogDdbTokens.NAME_VIEW_COUNT, CommerceCatalogDdbSchema.FIELD_VIEW_COUNT);
    names.put(CommerceCatalogDdbTokens.NAME_SEARCHABLE, CommerceCatalogDdbSchema.FIELD_SEARCHABLE);
    names.put(CommerceCatalogDdbTokens.NAME_CREATED_AT, CommerceCatalogDdbSchema.FIELD_CREATED_AT);
    names.put(CommerceCatalogDdbTokens.NAME_UPDATED_AT, CommerceCatalogDdbSchema.FIELD_UPDATED_AT);
    names.put(
        CommerceCatalogDdbTokens.NAME_SALE_START_AT, CommerceCatalogDdbSchema.FIELD_SALE_START_AT);
    names.put(
        CommerceCatalogDdbTokens.NAME_SALE_END_AT, CommerceCatalogDdbSchema.FIELD_SALE_END_AT);
    names.put(CommerceCatalogDdbTokens.NAME_VER, CommerceCatalogDdbSchema.FIELD_VER);
    return names;
  }

  public static String nameOfCatalogField(String field) {
    for (Map.Entry<String, String> entry : namesForCatalogFields().entrySet()) {
      if (entry.getValue().equals(field)) {
        return entry.getKey();
      }
    }
    throw new IllegalArgumentException("Unsupported commerce catalog field: " + field);
  }

  public static String valueSourceId() {
    return CommerceCatalogDdbTokens.VALUE_SOURCE_ID;
  }

  public static String valueSourceType() {
    return CommerceCatalogDdbTokens.VALUE_SOURCE_TYPE;
  }

  public static String valueCatalogType() {
    return CommerceCatalogDdbTokens.VALUE_CATALOG_TYPE;
  }

  public static String valueStatus() {
    return CommerceCatalogDdbTokens.VALUE_STATUS;
  }

  public static String valueCatalogStatus() {
    return CommerceCatalogDdbTokens.VALUE_CATALOG_STATUS;
  }

  public static String valueSourceStatus() {
    return CommerceCatalogDdbTokens.VALUE_SOURCE_STATUS;
  }

  public static String valueOwnerSub() {
    return CommerceCatalogDdbTokens.VALUE_OWNER_SUB;
  }

  public static String valueOwnerEmojiItemKey() {
    return CommerceCatalogDdbTokens.VALUE_OWNER_EMOJI_ITEM_KEY;
  }

  public static String valueName() {
    return CommerceCatalogDdbTokens.VALUE_NAME;
  }

  public static String valueDescription() {
    return CommerceCatalogDdbTokens.VALUE_DESCRIPTION;
  }

  public static String valueThumbnailKey() {
    return CommerceCatalogDdbTokens.VALUE_THUMBNAIL_KEY;
  }

  public static String valuePrice() {
    return CommerceCatalogDdbTokens.VALUE_PRICE;
  }

  public static String valueTags() {
    return CommerceCatalogDdbTokens.VALUE_TAGS;
  }

  public static String valueViewCount() {
    return CommerceCatalogDdbTokens.VALUE_VIEW_COUNT;
  }

  public static String valueSearchable() {
    return CommerceCatalogDdbTokens.VALUE_SEARCHABLE;
  }

  public static String valueCreatedAt() {
    return CommerceCatalogDdbTokens.VALUE_CREATED_AT;
  }

  public static String valueUpdatedAt() {
    return CommerceCatalogDdbTokens.VALUE_UPDATED_AT;
  }

  public static String valueSaleStartAt() {
    return CommerceCatalogDdbTokens.VALUE_SALE_START_AT;
  }

  public static String valueSaleEndAt() {
    return CommerceCatalogDdbTokens.VALUE_SALE_END_AT;
  }

  public static String valueExpectedVer() {
    return CommerceCatalogDdbTokens.VALUE_EXPECTED_VER;
  }

  public static String valueZero() {
    return CommerceCatalogDdbTokens.VALUE_ZERO;
  }

  public static String valueOne() {
    return CommerceCatalogDdbTokens.VALUE_ONE;
  }
}
