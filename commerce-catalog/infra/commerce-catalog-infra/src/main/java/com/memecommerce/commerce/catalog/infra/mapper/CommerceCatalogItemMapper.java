package com.memecommerce.commerce.catalog.infra.mapper;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.port.usecase.command.CommerceCatalogCommand;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CommerceCatalogItemMapper {

  private static final long INITIAL_VIEW_COUNT = 0L;
  private static final long INITIAL_VER = 0L;
  private static final long INCREMENT_VALUE = 1L;

  private CommerceCatalogItemMapper() {
  }

  public static CommerceCatalog toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) {
      return null;
    }

    return CommerceCatalog.builder()
        .id(readString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_ID))
        .sourceId(readString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SOURCE_ID))
        .sourceType(readSourceType(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE))
        .catalogType(readCatalogType(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE))
        .status(readCatalogStatus(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_STATUS))
        .catalogStatus(readString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS))
        .sourceStatus(readString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS))
        .ownerSub(readString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_OWNER_SUB))
        .ownerEmojiItemKey(readString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY))
        .name(readString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_NAME))
        .description(readString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_DESCRIPTION))
        .category(readString(item, CommerceCatalogDdbSchema.FIELD_CATEGORY))
        .color(readString(item, CommerceCatalogDdbSchema.FIELD_COLOR))
        .size(readString(item, CommerceCatalogDdbSchema.FIELD_SIZE))
        .certificatesToString(readStringList(item, CommerceCatalogDdbSchema.FIELD_CERTIFICATES_TO_STRING))
        .certVisibility(readBoolean(item, CommerceCatalogDdbSchema.FIELD_CERT_VISIBILITY, false))
        .thumbnailImageKey(readString(item, CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY))
        .price(readBigDecimal(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_PRICE))
        .tags(readCatalogTags(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_TAGS))
        .viewCount(readLong(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_VIEW_COUNT))
        .searchable(readBoolean(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SEARCHABLE, true))
        .createdAt(readInstant(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_CREATED_AT))
        .updatedAt(readInstant(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_UPDATED_AT))
        .ver(readLong(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_VER))
        .build();
  }

  public static Map<String, AttributeValue> toItem(CommerceCatalog catalog) {
    if (catalog == null) {
      return Map.of();
    }

    Map<String, AttributeValue> item = new HashMap<>();

    putString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_ID, catalog.getId());
    putString(item, com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SOURCE_ID, catalog.getSourceId());

    if (catalog.getSourceType() != null) {
      putString(
          item,
          com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE,
          catalog.getSourceType().getCode()
      );
    }

    if (catalog.getCatalogType() != null) {
      putString(
          item,
          com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE,
          catalog.getCatalogType().getCode()
      );
    }

    if (catalog.getStatus() != null) {
      putString(
          item,
          com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_STATUS,
          catalog.getStatus().getCode()
      );
    }

    putString(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS,
        catalog.getCatalogStatus()
    );

    putString(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS,
        catalog.getSourceStatus()
    );

    putString(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_OWNER_SUB,
        catalog.getOwnerSub()
    );

    putString(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY,
        catalog.getOwnerEmojiItemKey()
    );

    putString(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_NAME,
        catalog.getName()
    );

    putString(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_DESCRIPTION,
        catalog.getDescription()
    );
    putString(item, CommerceCatalogDdbSchema.FIELD_CATEGORY, catalog.getCategory().getCode());
    putString(item, CommerceCatalogDdbSchema.FIELD_COLOR, catalog.getColor().getCode());
    if (catalog.getSize() != null) putString(item, CommerceCatalogDdbSchema.FIELD_SIZE, catalog.getSize().getCode());
    item.put(CommerceCatalogDdbSchema.FIELD_CERTIFICATES_TO_STRING, stringListValue(catalog.getCertificatesToString()));
    item.put(CommerceCatalogDdbSchema.FIELD_CERT_VISIBILITY, AttributeValue.fromBool(catalog.isCertVisibility()));

    putString(
        item,
        CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY,
        catalog.getThumbnailImageKey()
    );

    putBigDecimal(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_PRICE,
        catalog.getPrice()
    );

    putCatalogTags(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_TAGS,
        catalog.getTags()
    );

    putLong(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_VIEW_COUNT,
        catalog.getViewCount()
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SEARCHABLE,
        AttributeValue.fromBool(catalog.isSearchable())
    );

    putInstant(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_CREATED_AT,
        catalog.getCreatedAt()
    );

    putInstant(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_UPDATED_AT,
        catalog.getUpdatedAt()
    );

    putLong(
        item,
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_VER,
        catalog.getVer()
    );

    return item;
  }

  public static Map<String, AttributeValue> toCreateItem(
      CommerceCatalogCommand command
  ) {
    Instant createdAt = parseInstant(
        "createdAt",
        command.getCreatedAt()
    );
    Instant projectedAt = parseInstant(
        "projectedAt",
        command.getProjectedAt()
    );

    Map<String, AttributeValue> item = new LinkedHashMap<>();

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_ID,
        stringValue(catalogId(command))
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SOURCE_ID,
        stringValue(command.getId())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE,
        stringValue(sourceType(command).getCode())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE,
        stringValue(catalogType(command).getCode())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_STATUS,
        stringValue(command.getStatus())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS,
        stringValue(catalogStatus(command))
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS,
        stringValue(sourceStatus(command))
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_OWNER_SUB,
        stringValue(command.getOwnerSub())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY,
        nullableStringValue(ownerEmojiItemKey(command))
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_NAME,
        stringValue(command.getName())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_DESCRIPTION,
        nullableStringValue(command.getDescription())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY,
        nullableStringValue(command.getCoverImageKey())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_PRICE,
        numberValue(command.getPrice())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_TAGS,
        stringListValue(command.getTags())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_VIEW_COUNT,
        numberValue(INITIAL_VIEW_COUNT)
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_SEARCHABLE,
        AttributeValue.fromBool(command.isSearchable())
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_CREATED_AT,
        instantValue(createdAt)
    );

    item.put(
        com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema.FIELD_UPDATED_AT,
        instantValue(projectedAt)
    );

    item.put(
        CommerceCatalogDdbSchema.FIELD_VER,
        numberValue(INITIAL_VER)
    );

    return item;
  }

  public static Map<String, AttributeValue> toPatchValues(
      CommerceCatalogCommand command
  ) {
    Map<String, AttributeValue> values = new LinkedHashMap<>();

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueSourceId(),
        stringValue(command.getId())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueSourceType(),
        stringValue(sourceType(command).getCode())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueCatalogType(),
        stringValue(catalogType(command).getCode())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueStatus(),
        stringValue(command.getStatus())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueCatalogStatus(),
        stringValue(catalogStatus(command))
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueSourceStatus(),
        stringValue(sourceStatus(command))
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueOwnerSub(),
        stringValue(command.getOwnerSub())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueOwnerEmojiItemKey(),
        nullableStringValue(ownerEmojiItemKey(command))
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueName(),
        stringValue(command.getName())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueDescription(),
        nullableStringValue(command.getDescription())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueThumbnailKey(),
        nullableStringValue(command.getCoverImageKey())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valuePrice(),
        numberValue(command.getPrice())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueTags(),
        stringListValue(command.getTags())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueSearchable(),
        AttributeValue.fromBool(command.isSearchable())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueUpdatedAt(),
        instantValue(parseInstant("projectedAt", command.getProjectedAt()))
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueZero(),
        numberValue(INITIAL_VER)
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueOne(),
        numberValue(INCREMENT_VALUE)
    );

    return values;
  }

  public static Map<String, AttributeValue> toStatusValues(
      CommerceCatalogCommand command
  ) {
    Map<String, AttributeValue> values = new LinkedHashMap<>();

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueSourceId(),
        stringValue(command.getId())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueSourceType(),
        stringValue(sourceType(command).getCode())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueStatus(),
        stringValue(command.getStatus())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueCatalogStatus(),
        stringValue(catalogStatus(command))
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueSourceStatus(),
        stringValue(sourceStatus(command))
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueOwnerEmojiItemKey(),
        nullableStringValue(ownerEmojiItemKey(command))
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueSearchable(),
        AttributeValue.fromBool(command.isSearchable())
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueUpdatedAt(),
        instantValue(parseInstant("projectedAt", command.getProjectedAt()))
    );

    values.put(
        com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions.valueZero(),
        numberValue(INITIAL_VER)
    );

    values.put(
        CommerceCatalogDdbExpressions.valueOne(),
        numberValue(INCREMENT_VALUE)
    );

    return values;
  }

  public static String catalogId(CommerceCatalogCommand command) {
    return sourceType(command).getCode() + "#" + command.getId();
  }

  public static AttributeValue stringAttr(String value) {
    return AttributeValue.fromS(value);
  }

  private static String catalogStatus(CommerceCatalogCommand command) {
    return catalogType(command).getCode() + "#" + normalizeStatus(command.getStatus());
  }

  private static String sourceStatus(CommerceCatalogCommand command) {
    return sourceType(command).getCode() + "#" + normalizeStatus(command.getStatus());
  }

  private static CommerceCatalogSourceType sourceType(CommerceCatalogCommand command) {
    return CommerceCatalogSourceType.fromCode(command.getSourceType());
  }

  private static CommerceCatalogType catalogType(CommerceCatalogCommand command) {
    return CommerceCatalogType.fromCode(command.getCatalogType());
  }

  private static String ownerEmojiItemKey(CommerceCatalogCommand command) {
    if (catalogType(command) != CommerceCatalogType.EMOJI_ITEM) {
      return null;
    }
    return CommerceCatalog.ownerEmojiItemKeyOf(command.getOwnerSub());
  }

  private static String normalizeStatus(String status) {
    if (status == null || status.isBlank()) {
      throw new IllegalArgumentException(
          "status must not be blank"
      );
    }

    return status.trim().toUpperCase();
  }

  private static Instant parseInstant(
      String fieldName,
      String value
  ) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(
          fieldName + " must not be blank"
      );
    }

    try {
      return Instant.parse(value);
    } catch (DateTimeException exception) {
      throw new IllegalArgumentException(
          fieldName + " must be a valid ISO-8601 instant",
          exception
      );
    }
  }

  private static AttributeValue stringValue(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(
          "DynamoDB string value must not be blank"
      );
    }

    return AttributeValue.fromS(value);
  }

  private static AttributeValue nullableStringValue(String value) {
    if (value == null || value.isBlank()) {
      return nullValue();
    }

    return AttributeValue.fromS(value);
  }

  private static AttributeValue numberValue(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(
          "DynamoDB number value must not be blank"
      );
    }

    try {
      return AttributeValue.fromN(
          new BigDecimal(value).toPlainString()
      );
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(
          "price must be a valid decimal number",
          exception
      );
    }
  }

  private static AttributeValue numberValue(long value) {
    return AttributeValue.fromN(
        Long.toString(value)
    );
  }

  private static AttributeValue instantValue(Instant value) {
    return AttributeValue.fromN(
        Long.toString(value.toEpochMilli())
    );
  }

  private static AttributeValue stringListValue(List<String> values) {
    if (values == null || values.isEmpty()) {
      return AttributeValue.fromL(List.of());
    }

    List<AttributeValue> attributes =
        new ArrayList<>(values.size());

    for (String value : values) {
      if (value == null || value.isBlank()) {
        throw new IllegalArgumentException(
            "tags contains blank value"
        );
      }

      attributes.add(
          AttributeValue.fromS(value)
      );
    }

    return AttributeValue.fromL(attributes);
  }

  private static AttributeValue nullValue() {
    return AttributeValue.builder()
        .nul(true)
        .build();
  }

  private static void putString(
      Map<String, AttributeValue> item,
      String key,
      String value
  ) {
    if (value == null || value.isBlank()) {
      return;
    }

    item.put(
        key,
        AttributeValue.fromS(value)
    );
  }

  private static void putLong(
      Map<String, AttributeValue> item,
      String key,
      Long value
  ) {
    if (value == null) {
      return;
    }

    item.put(
        key,
        AttributeValue.fromN(Long.toString(value))
    );
  }

  private static void putBigDecimal(
      Map<String, AttributeValue> item,
      String key,
      BigDecimal value
  ) {
    if (value == null) {
      return;
    }

    item.put(
        key,
        AttributeValue.fromN(value.toPlainString())
    );
  }

  private static void putInstant(
      Map<String, AttributeValue> item,
      String key,
      Instant value
  ) {
    if (value == null) {
      return;
    }

    item.put(
        key,
        AttributeValue.fromN(Long.toString(value.toEpochMilli()))
    );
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
          values.add(
              AttributeValue.fromS(tag.name())
          );
        }
      }
    }

    item.put(
        key,
        AttributeValue.fromL(values)
    );
  }

  private static String readString(
      Map<String, AttributeValue> item,
      String key
  ) {
    AttributeValue value = item.get(key);

    if (value == null || Boolean.TRUE.equals(value.nul())) {
      return null;
    }

    return value.s();
  }

  private static Long readLong(
      Map<String, AttributeValue> item,
      String key
  ) {
    AttributeValue value = item.get(key);

    if (value == null || value.n() == null) {
      return null;
    }

    return Long.valueOf(value.n());
  }

  private static BigDecimal readBigDecimal(
      Map<String, AttributeValue> item,
      String key
  ) {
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

  private static Instant readInstant(
      Map<String, AttributeValue> item,
      String key
  ) {
    Long epochMillis = readLong(item, key);

    return epochMillis == null
        ? null
        : Instant.ofEpochMilli(epochMillis);
  }

  private static CommerceCatalogSourceType readSourceType(
      Map<String, AttributeValue> item,
      String key
  ) {
    String value = readString(item, key);

    return value == null
        ? null
        : CommerceCatalogSourceType.fromCode(value);
  }

  private static CommerceCatalogType readCatalogType(
      Map<String, AttributeValue> item,
      String key
  ) {
    String value = readString(item, key);

    return value == null
        ? null
        : CommerceCatalogType.fromCode(value);
  }

  private static CommerceCatalogStatus readCatalogStatus(
      Map<String, AttributeValue> item,
      String key
  ) {
    String value = readString(item, key);

    return value == null
        ? null
        : CommerceCatalogStatus.fromCode(value);
  }

  private static List<CatalogTag> readCatalogTags(
      Map<String, AttributeValue> item,
      String key
  ) {
    AttributeValue value = item.get(key);

    if (value == null || value.l() == null || value.l().isEmpty()) {
      return List.of();
    }

    List<CatalogTag> tags = new ArrayList<>();

    for (AttributeValue tagValue : value.l()) {
      if (tagValue == null
          || tagValue.s() == null
          || tagValue.s().isBlank()) {
        continue;
      }

      tags.add(
          CatalogTag.valueOf(
              tagValue.s().trim().toUpperCase()
          )
      );
    }

    return tags;
  }

  private static List<String> readStringList(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.l() == null) return List.of();
    return value.l().stream().map(AttributeValue::s).filter(java.util.Objects::nonNull).toList();
  }
}
