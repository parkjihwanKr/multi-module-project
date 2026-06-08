package com.memecommerce.commerce.catalog.infra.mapper;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.infra.constants.CommerceCatalogDdbSchema;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CommerceCatalogItemMapper {

  private CommerceCatalogItemMapper() {
  }

  public static CommerceCatalog toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) {
      return null;
    }

    return CommerceCatalog.builder()
        .id(readString(item, CommerceCatalogDdbSchema.FIELD_ID))
        .sourceId(readString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_ID))
        .sourceType(readSourceType(item, CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE))
        .catalogType(readCatalogType(item, CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE))
        .status(readCatalogStatus(item, CommerceCatalogDdbSchema.FIELD_STATUS))
        .catalogStatus(readString(item, CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS))
        .sourceStatus(readString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS))
        .ownerSub(readString(item, CommerceCatalogDdbSchema.FIELD_OWNER_SUB))
        .ownerEmojiItemKey(readString(item, CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY))
        .name(readString(item, CommerceCatalogDdbSchema.FIELD_NAME))
        .description(readString(item, CommerceCatalogDdbSchema.FIELD_DESCRIPTION))
        .thumbnailKey(readString(item, CommerceCatalogDdbSchema.FIELD_THUMBNAIL_KEY))
        .price(readBigDecimal(item, CommerceCatalogDdbSchema.FIELD_PRICE))
        .tags(readCatalogTags(item, CommerceCatalogDdbSchema.FIELD_TAGS))
        .viewCount(readLong(item, CommerceCatalogDdbSchema.FIELD_VIEW_COUNT))
        .searchable(readBoolean(item, CommerceCatalogDdbSchema.FIELD_SEARCHABLE, true))
        .createdAt(readInstant(item, CommerceCatalogDdbSchema.FIELD_CREATED_AT))
        .updatedAt(readInstant(item, CommerceCatalogDdbSchema.FIELD_UPDATED_AT))
        .ver(readLong(item, CommerceCatalogDdbSchema.FIELD_VER))
        .build();
  }

  public static Map<String, AttributeValue> toItem(CommerceCatalog catalog) {
    if (catalog == null) {
      return Map.of();
    }

    Map<String, AttributeValue> item = new HashMap<>();

    putString(item, CommerceCatalogDdbSchema.FIELD_ID, catalog.getId());
    putString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_ID, catalog.getSourceId());

    if (catalog.getSourceType() != null) {
      putString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE, catalog.getSourceType().getCode());
    }

    if (catalog.getCatalogType() != null) {
      putString(item, CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE, catalog.getCatalogType().getCode());
    }

    if (catalog.getStatus() != null) {
      putString(item, CommerceCatalogDdbSchema.FIELD_STATUS, catalog.getStatus().getCode());
    }

    putString(item, CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS, catalog.getCatalogStatus());
    putString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS, catalog.getSourceStatus());
    putString(item, CommerceCatalogDdbSchema.FIELD_OWNER_SUB, catalog.getOwnerSub());
    putString(item, CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY, catalog.getOwnerEmojiItemKey());
    putString(item, CommerceCatalogDdbSchema.FIELD_NAME, catalog.getName());
    putString(item, CommerceCatalogDdbSchema.FIELD_DESCRIPTION, catalog.getDescription());
    putString(item, CommerceCatalogDdbSchema.FIELD_THUMBNAIL_KEY, catalog.getThumbnailKey());

    putBigDecimal(item, CommerceCatalogDdbSchema.FIELD_PRICE, catalog.getPrice());
    putCatalogTags(item, CommerceCatalogDdbSchema.FIELD_TAGS, catalog.getTags());
    putLong(item, CommerceCatalogDdbSchema.FIELD_VIEW_COUNT, catalog.getViewCount());
    item.put(CommerceCatalogDdbSchema.FIELD_SEARCHABLE, AttributeValue.fromBool(catalog.isSearchable()));
    putInstant(item, CommerceCatalogDdbSchema.FIELD_CREATED_AT, catalog.getCreatedAt());
    putInstant(item, CommerceCatalogDdbSchema.FIELD_UPDATED_AT, catalog.getUpdatedAt());
    putLong(item, CommerceCatalogDdbSchema.FIELD_VER, catalog.getVer());

    return item;
  }

  public static AttributeValue stringAttr(String value) {
    return AttributeValue.fromS(value);
  }

  private static void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value == null || value.isBlank()) {
      return;
    }
    item.put(key, AttributeValue.fromS(value));
  }

  private static void putLong(Map<String, AttributeValue> item, String key, Long value) {
    if (value == null) {
      return;
    }
    item.put(key, AttributeValue.fromN(Long.toString(value)));
  }

  private static void putBigDecimal(Map<String, AttributeValue> item, String key, BigDecimal value) {
    if (value == null) {
      return;
    }
    item.put(key, AttributeValue.fromN(value.toPlainString()));
  }

  private static void putInstant(Map<String, AttributeValue> item, String key, Instant value) {
    if (value == null) {
      return;
    }
    item.put(key, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
  }

  private static void putCatalogTags(
      Map<String, AttributeValue> item,
      String key,
      List<CatalogTag> tags
  ) {
    List<AttributeValue> values = new ArrayList<>();

    if (tags != null) {
      for (CatalogTag tag : tags) {
        if (tag != null) {
          values.add(AttributeValue.fromS(tag.name()));
        }
      }
    }

    item.put(key, AttributeValue.fromL(values));
  }

  private static String readString(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || Boolean.TRUE.equals(value.nul())) {
      return null;
    }
    return value.s();
  }

  private static Long readLong(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null) {
      return null;
    }
    return Long.valueOf(value.n());
  }

  private static BigDecimal readBigDecimal(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null) {
      return null;
    }
    return new BigDecimal(value.n());
  }

  private static boolean readBoolean(
      Map<String, AttributeValue> item,
      String key,
      boolean defaultValue
  ) {
    AttributeValue value = item.get(key);
    if (value == null || value.bool() == null) {
      return defaultValue;
    }
    return value.bool();
  }

  private static Instant readInstant(Map<String, AttributeValue> item, String key) {
    Long epochMillis = readLong(item, key);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  private static CommerceCatalogSourceType readSourceType(
      Map<String, AttributeValue> item,
      String key
  ) {
    String value = readString(item, key);
    return value == null ? null : CommerceCatalogSourceType.fromCode(value);
  }

  private static CommerceCatalogType readCatalogType(
      Map<String, AttributeValue> item,
      String key
  ) {
    String value = readString(item, key);
    return value == null ? null : CommerceCatalogType.fromCode(value);
  }

  private static CommerceCatalogStatus readCatalogStatus(
      Map<String, AttributeValue> item,
      String key
  ) {
    String value = readString(item, key);
    return value == null ? null : CommerceCatalogStatus.fromCode(value);
  }

  private static List<CatalogTag> readCatalogTags(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.l() == null || value.l().isEmpty()) {
      return List.of();
    }

    List<CatalogTag> tags = new ArrayList<>();
    for (AttributeValue tagValue : value.l()) {
      if (tagValue == null || tagValue.s() == null || tagValue.s().isBlank()) {
        continue;
      }

      tags.add(CatalogTag.valueOf(tagValue.s().trim().toUpperCase()));
    }

    return tags;
  }
}