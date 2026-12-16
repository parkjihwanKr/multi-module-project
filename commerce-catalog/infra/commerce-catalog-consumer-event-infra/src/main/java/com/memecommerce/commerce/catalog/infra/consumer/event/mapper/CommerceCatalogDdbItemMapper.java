package com.memecommerce.commerce.catalog.infra.consumer.event.mapper;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogSourceType;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogStatus;
import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalogType;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.infra.ddb.constants.CommerceCatalogDdbTokens;
import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogDdbSchema;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.CommerceCatalogCommand;
import com.memecommerce.common.domain.catalog.CatalogSearchText;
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

public final class CommerceCatalogDdbItemMapper {

  private static final long INITIAL_VIEW_COUNT = 0L;
  private static final long INITIAL_VER = 0L;
  private static final long INCREMENT_VALUE = 1L;

  private CommerceCatalogDdbItemMapper() {}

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
        .ownerNickname(readString(item, CommerceCatalogDdbSchema.FIELD_OWNER_NICKNAME))
        .ownerEmojiItemKey(readString(item, CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY))
        .name(readString(item, CommerceCatalogDdbSchema.FIELD_NAME))
        .description(readString(item, CommerceCatalogDdbSchema.FIELD_DESCRIPTION))
        .category(readString(item, CommerceCatalogDdbSchema.FIELD_CATEGORY))
        .colorCodes(readOptionCodes(item, CommerceCatalogDdbSchema.FIELD_COLOR))
        .sizeCodes(readOptionCodes(item, CommerceCatalogDdbSchema.FIELD_SIZE))
        .certificatesToString(
            readStringList(item, CommerceCatalogDdbSchema.FIELD_CERTIFICATES_TO_STRING))
        .certVisibility(readBoolean(item, CommerceCatalogDdbSchema.FIELD_CERT_VISIBILITY, false))
        .thumbnailImageKey(readString(item, CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY))
        .imageKeyList(readStringList(item, CommerceCatalogDdbSchema.FIELD_IMAGE_KEY_LIST))
        .price(readBigDecimal(item, CommerceCatalogDdbSchema.FIELD_PRICE))
        .tags(readCatalogTags(item, CommerceCatalogDdbSchema.FIELD_TAGS))
        .viewCount(readLong(item, CommerceCatalogDdbSchema.FIELD_VIEW_COUNT))
        .searchable(readBoolean(item, CommerceCatalogDdbSchema.FIELD_SEARCHABLE, true))
        .searchBoostScore(readLong(item, CommerceCatalogDdbSchema.FIELD_SEARCH_BOOST_SCORE))
        .createdAt(readInstant(item, CommerceCatalogDdbSchema.FIELD_CREATED_AT))
        .updatedAt(readInstant(item, CommerceCatalogDdbSchema.FIELD_UPDATED_AT))
        .saleStartAt(readInstant(item, CommerceCatalogDdbSchema.FIELD_SALE_START_AT))
        .saleEndAt(readInstant(item, CommerceCatalogDdbSchema.FIELD_SALE_END_AT))
        .ver(readLong(item, CommerceCatalogDdbSchema.FIELD_VER))
        .build();
  }

  public static Map<String, AttributeValue> toItem(CommerceCatalog catalog) {
    if (catalog == null) {
      return Map.of();
    }

    Map<String, AttributeValue> item = new HashMap<>();
    item.put(
        CommerceCatalogDdbSchema.FIELD_SEARCH_NAME_KEY,
        stringValue(CatalogSearchText.nameKey(catalog.getName())));

    putString(item, CommerceCatalogDdbSchema.FIELD_ID, catalog.getId());
    putString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_ID, catalog.getSourceId());

    if (catalog.getSourceType() != null) {
      putString(
          item, CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE, catalog.getSourceType().getCode());
    }

    if (catalog.getCatalogType() != null) {
      putString(
          item, CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE, catalog.getCatalogType().getCode());
    }

    if (catalog.getStatus() != null) {
      putString(item, CommerceCatalogDdbSchema.FIELD_STATUS, catalog.getStatus().getCode());
    }

    putString(item, CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS, catalog.getCatalogStatus());

    putString(item, CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS, catalog.getSourceStatus());

    putString(item, CommerceCatalogDdbSchema.FIELD_OWNER_SUB, catalog.getOwnerSub());
    putString(item, CommerceCatalogDdbSchema.FIELD_OWNER_NICKNAME, catalog.getOwnerNickname());

    putString(
        item, CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY, catalog.getOwnerEmojiItemKey());

    putString(item, CommerceCatalogDdbSchema.FIELD_NAME, catalog.getName());

    putString(item, CommerceCatalogDdbSchema.FIELD_DESCRIPTION, catalog.getDescription());

    putString(
        item, CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY, catalog.getThumbnailImageKey());
    item.put(
        CommerceCatalogDdbSchema.FIELD_IMAGE_KEY_LIST, stringListValue(catalog.getImageKeyList()));
    item.put(
        CommerceCatalogDdbSchema.FIELD_COLOR,
        stringListValue(
            catalog.getCatalogType() == CommerceCatalogType.PRODUCT
                ? catalog.getColor().stream().map(value -> value.getCode()).toList()
                : java.util.List.of()));
    item.put(
        CommerceCatalogDdbSchema.FIELD_SIZE,
        stringListValue(
            catalog.getCatalogType() == CommerceCatalogType.PRODUCT
                ? catalog.getSize().stream().map(value -> value.getCode()).toList()
                : java.util.List.of()));

    putBigDecimal(item, CommerceCatalogDdbSchema.FIELD_PRICE, catalog.getPrice());

    putCatalogTags(item, CommerceCatalogDdbSchema.FIELD_TAGS, catalog.getTags());

    putLong(item, CommerceCatalogDdbSchema.FIELD_VIEW_COUNT, catalog.getViewCount());
    putLong(item, CommerceCatalogDdbSchema.FIELD_SEARCH_BOOST_SCORE, catalog.getSearchBoostScore());

    item.put(
        CommerceCatalogDdbSchema.FIELD_SEARCHABLE, AttributeValue.fromBool(catalog.isSearchable()));

    putInstant(item, CommerceCatalogDdbSchema.FIELD_CREATED_AT, catalog.getCreatedAt());

    putInstant(item, CommerceCatalogDdbSchema.FIELD_UPDATED_AT, catalog.getUpdatedAt());

    putInstant(item, CommerceCatalogDdbSchema.FIELD_SALE_START_AT, catalog.getSaleStartAt());

    putInstant(item, CommerceCatalogDdbSchema.FIELD_SALE_END_AT, catalog.getSaleEndAt());

    putLong(item, CommerceCatalogDdbSchema.FIELD_VER, catalog.getVer());

    return item;
  }

  public static Map<String, AttributeValue> toCreateItem(CommerceCatalogCommand command) {
    Instant createdAt = parseInstant("createdAt", command.getCreatedAt());
    Instant projectedAt = parseInstant("projectedAt", command.getProjectedAt());

    Map<String, AttributeValue> item = new LinkedHashMap<>();

    item.put(CommerceCatalogDdbSchema.FIELD_ID, stringValue(catalogId(command)));

    item.put(CommerceCatalogDdbSchema.FIELD_SOURCE_ID, stringValue(command.getId()));

    item.put(
        CommerceCatalogDdbSchema.FIELD_SOURCE_TYPE, stringValue(sourceType(command).getCode()));

    item.put(
        CommerceCatalogDdbSchema.FIELD_CATALOG_TYPE, stringValue(catalogType(command).getCode()));

    item.put(
        CommerceCatalogDdbSchema.FIELD_STATUS,
        stringValue(CommerceCatalogStatus.fromCode(command.getStatus()).getCode()));

    item.put(CommerceCatalogDdbSchema.FIELD_CATALOG_STATUS, stringValue(catalogStatus(command)));

    item.put(CommerceCatalogDdbSchema.FIELD_SOURCE_STATUS, stringValue(sourceStatus(command)));

    item.put(CommerceCatalogDdbSchema.FIELD_OWNER_SUB, stringValue(command.getOwnerSub()));
    item.put(
        CommerceCatalogDdbSchema.FIELD_OWNER_NICKNAME, stringValue(command.getOwnerNickname()));

    putOptionalString(
        item, CommerceCatalogDdbSchema.FIELD_OWNER_EMOJI_ITEM_KEY, ownerEmojiItemKey(command));

    item.put(CommerceCatalogDdbSchema.FIELD_NAME, stringValue(command.getName()));
    item.put(
        CommerceCatalogDdbSchema.FIELD_SEARCH_NAME_KEY,
        stringValue(CatalogSearchText.nameKey(command.getName())));

    item.put(
        CommerceCatalogDdbSchema.FIELD_DESCRIPTION, nullableStringValue(command.getDescription()));
    item.put(CommerceCatalogDdbSchema.FIELD_CATEGORY, categoryValue(command));
    item.put(
        CommerceCatalogDdbSchema.FIELD_COLOR,
        stringListValue(
            catalogType(command) == CommerceCatalogType.PRODUCT
                ? command.getColor()
                : java.util.List.of()));
    item.put(
        CommerceCatalogDdbSchema.FIELD_SIZE,
        stringListValue(
            catalogType(command) == CommerceCatalogType.PRODUCT
                ? command.getSize()
                : java.util.List.of()));
    item.put(
        CommerceCatalogDdbSchema.FIELD_CERTIFICATES_TO_STRING,
        stringListValue(command.getCertificatesToString()));
    item.put(
        CommerceCatalogDdbSchema.FIELD_CERT_VISIBILITY,
        AttributeValue.fromBool(command.isCertVisibility()));

    item.put(
        CommerceCatalogDdbSchema.FIELD_THUMBNAIL_IMAGE_KEY,
        nullableStringValue(command.getCoverImageKey()));
    item.put(
        CommerceCatalogDdbSchema.FIELD_IMAGE_KEY_LIST, stringListValue(command.getImageKeyList()));

    item.put(CommerceCatalogDdbSchema.FIELD_PRICE, numberValue(command));

    item.put(CommerceCatalogDdbSchema.FIELD_TAGS, stringListValue(command.getTags()));

    item.put(CommerceCatalogDdbSchema.FIELD_VIEW_COUNT, numberValue(INITIAL_VIEW_COUNT));
    item.put(CommerceCatalogDdbSchema.FIELD_SEARCH_BOOST_SCORE, numberValue(0L));

    item.put(
        CommerceCatalogDdbSchema.FIELD_SEARCHABLE, AttributeValue.fromBool(true));

    item.put(CommerceCatalogDdbSchema.FIELD_CREATED_AT, instantValue(createdAt));

    item.put(CommerceCatalogDdbSchema.FIELD_UPDATED_AT, instantValue(projectedAt));

    item.put(
        CommerceCatalogDdbSchema.FIELD_SALE_START_AT,
        nullableInstantValue(command.getSaleStartAt()));

    item.put(
        CommerceCatalogDdbSchema.FIELD_SALE_END_AT, nullableInstantValue(command.getSaleEndAt()));

    item.put(CommerceCatalogDdbSchema.FIELD_VER, numberValue(INITIAL_VER));

    return item;
  }

  public static Map<String, AttributeValue> toPatchValues(CommerceCatalogCommand command) {
    Map<String, AttributeValue> values = new LinkedHashMap<>();

    values.put(CommerceCatalogDdbExpressions.valueSourceId(), stringValue(command.getId()));

    values.put(
        CommerceCatalogDdbExpressions.valueSourceType(),
        stringValue(sourceType(command).getCode()));

    values.put(
        CommerceCatalogDdbExpressions.valueCatalogType(),
        stringValue(catalogType(command).getCode()));

    values.put(
        CommerceCatalogDdbExpressions.valueStatus(),
        stringValue(CommerceCatalogStatus.fromCode(command.getStatus()).getCode()));

    values.put(
        CommerceCatalogDdbExpressions.valueCatalogStatus(), stringValue(catalogStatus(command)));

    values.put(
        CommerceCatalogDdbExpressions.valueSourceStatus(), stringValue(sourceStatus(command)));

    values.put(CommerceCatalogDdbExpressions.valueOwnerSub(), stringValue(command.getOwnerSub()));
    values.put(
        CommerceCatalogDdbTokens.VALUE_OWNER_NICKNAME, stringValue(command.getOwnerNickname()));

    values.put(CommerceCatalogDdbExpressions.valueName(), stringValue(command.getName()));
    values.put(
        CommerceCatalogDdbTokens.VALUE_SEARCH_NAME_KEY,
        stringValue(CatalogSearchText.nameKey(command.getName())));

    values.put(
        CommerceCatalogDdbExpressions.valueDescription(),
        nullableStringValue(command.getDescription()));
    values.put(CommerceCatalogDdbTokens.VALUE_CATEGORY, categoryValue(command));
    values.put(
        CommerceCatalogDdbTokens.VALUE_COLOR,
        stringListValue(
            catalogType(command) == CommerceCatalogType.PRODUCT
                ? command.getColor()
                : java.util.List.of()));
    values.put(
        CommerceCatalogDdbTokens.VALUE_SIZE,
        stringListValue(
            catalogType(command) == CommerceCatalogType.PRODUCT
                ? command.getSize()
                : java.util.List.of()));
    values.put(
        CommerceCatalogDdbTokens.VALUE_CERTIFICATES_TO_STRING,
        stringListValue(command.getCertificatesToString()));
    values.put(
        CommerceCatalogDdbTokens.VALUE_CERT_VISIBILITY,
        AttributeValue.fromBool(command.isCertVisibility()));

    values.put(
        CommerceCatalogDdbExpressions.valueThumbnailKey(),
        nullableStringValue(command.getCoverImageKey()));
    values.put(
        CommerceCatalogDdbTokens.VALUE_IMAGE_KEY_LIST, stringListValue(command.getImageKeyList()));

    values.put(CommerceCatalogDdbExpressions.valuePrice(), numberValue(command.getPrice()));

    values.put(CommerceCatalogDdbExpressions.valueTags(), stringListValue(command.getTags()));

    values.put(
        CommerceCatalogDdbExpressions.valueSearchable(),
        AttributeValue.fromBool(true));

    values.put(
        CommerceCatalogDdbExpressions.valueUpdatedAt(),
        instantValue(parseInstant("projectedAt", command.getProjectedAt())));

    values.put(
        CommerceCatalogDdbExpressions.valueSaleStartAt(),
        instantValue(parseInstant("saleStartAt", command.getSaleStartAt())));

    values.put(
        CommerceCatalogDdbExpressions.valueSaleEndAt(),
        instantValue(parseInstant("saleEndAt", command.getSaleEndAt())));

    values.put(CommerceCatalogDdbExpressions.valueZero(), numberValue(INITIAL_VER));

    values.put(CommerceCatalogDdbExpressions.valueOne(), numberValue(INCREMENT_VALUE));

    values.put(":policyViolation", AttributeValue.fromS("POLICY_VIOLATION"));
    return values;
  }

  public static Map<String, AttributeValue> toStatusValues(CommerceCatalogCommand command) {
    Map<String, AttributeValue> values = new LinkedHashMap<>();

    values.put(CommerceCatalogDdbExpressions.valueSourceId(), stringValue(command.getId()));

    values.put(
        CommerceCatalogDdbExpressions.valueSourceType(),
        stringValue(sourceType(command).getCode()));

    values.put(
        CommerceCatalogDdbExpressions.valueStatus(),
        stringValue(CommerceCatalogStatus.fromCode(command.getStatus()).getCode()));

    values.put(
        CommerceCatalogDdbExpressions.valueCatalogStatus(), stringValue(catalogStatus(command)));

    values.put(
        CommerceCatalogDdbExpressions.valueSourceStatus(), stringValue(sourceStatus(command)));

    values.put(
        CommerceCatalogDdbExpressions.valueSearchable(),
        AttributeValue.fromBool(true));

    values.put(
        CommerceCatalogDdbExpressions.valueUpdatedAt(),
        instantValue(parseInstant("projectedAt", command.getProjectedAt())));

    values.put(CommerceCatalogDdbExpressions.valueZero(), numberValue(INITIAL_VER));

    values.put(CommerceCatalogDdbExpressions.valueOne(), numberValue(INCREMENT_VALUE));

    values.put(":policyViolation", AttributeValue.fromS("POLICY_VIOLATION"));
    return values;
  }

  public static String catalogId(CommerceCatalogCommand command) {
    return sourceType(command).getCode() + "#" + command.getId();
  }

  public static AttributeValue stringAttr(String value) {
    return AttributeValue.fromS(value);
  }

  private static String catalogStatus(CommerceCatalogCommand command) {
    return catalogType(command).getCode()
        + "#"
        + CommerceCatalogStatus.fromCode(command.getStatus()).getCode();
  }

  private static String sourceStatus(CommerceCatalogCommand command) {
    return sourceType(command).getCode() + "#" + normalizeStatus(command.getSourceStatus());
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
      throw new IllegalArgumentException("status must not be blank");
    }

    return status.trim().toUpperCase();
  }

  private static Instant parseInstant(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }

    try {
      return Instant.parse(value);
    } catch (DateTimeException exception) {
      throw new IllegalArgumentException(
          fieldName + " must be a valid ISO-8601 instant", exception);
    }
  }

  private static AttributeValue stringValue(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("DynamoDB string value must not be blank");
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
      throw new IllegalArgumentException("DynamoDB number value must not be blank");
    }

    try {
      return AttributeValue.fromN(new BigDecimal(value).toPlainString());
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException("price must be a valid decimal number", exception);
    }
  }

  private static AttributeValue numberValue(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  private static AttributeValue instantValue(Instant value) {
    return AttributeValue.fromN(Long.toString(value.toEpochMilli()));
  }

  private static AttributeValue stringListValue(List<String> values) {
    if (values == null || values.isEmpty()) {
      return AttributeValue.fromL(List.of());
    }

    List<AttributeValue> attributes = new ArrayList<>(values.size());

    for (String value : values) {
      if (value == null || value.isBlank()) {
        throw new IllegalArgumentException("tags contains blank value");
      }

      attributes.add(AttributeValue.fromS(value));
    }

    return AttributeValue.fromL(attributes);
  }

  private static AttributeValue nullValue() {
    return AttributeValue.builder().nul(true).build();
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

  private static void putBigDecimal(
      Map<String, AttributeValue> item, String key, BigDecimal value) {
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
      Map<String, AttributeValue> item, String key, List<CatalogTag> tags) {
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
      Map<String, AttributeValue> item, String key, boolean defaultValue) {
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
      Map<String, AttributeValue> item, String key) {
    String value = readString(item, key);

    return value == null ? null : CommerceCatalogSourceType.fromCode(value);
  }

  private static CommerceCatalogType readCatalogType(Map<String, AttributeValue> item, String key) {
    String value = readString(item, key);

    return value == null ? null : CommerceCatalogType.fromCode(value);
  }

  private static CommerceCatalogStatus readCatalogStatus(
      Map<String, AttributeValue> item, String key) {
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

  private static AttributeValue numberValue(CommerceCatalogCommand command) {
    if (command.getPrice() == null || command.getPrice().isBlank()) {
      if (CommerceCatalogSourceType.MEME_EMOJI.getCode().equals(command.getSourceType())) {
        return AttributeValue.fromNul(true);
      }
      throw new IllegalArgumentException("price는 PRODUCT/EMOJI 카탈로그에서 필수입니다.");
    }
    return numberValue(command.getPrice());
  }

  private static AttributeValue categoryValue(CommerceCatalogCommand command) {
    String category = command.getCategory();
    if ((category == null || category.isBlank())
        && (CommerceCatalogSourceType.EMOJI.getCode().equals(command.getSourceType())
            || CommerceCatalogSourceType.MEME_EMOJI.getCode().equals(command.getSourceType()))) {
      return AttributeValue.fromS("DIGITAL");
    }
    return nullableStringValue(category);
  }

  private static AttributeValue nullableInstantValue(String value) {
    return value == null || value.isBlank()
        ? AttributeValue.fromNul(true)
        : instantValue(parseInstant("instant", value));
  }

  private static void putOptionalString(
      Map<String, AttributeValue> item, String field, String value) {
    if (value != null && !value.isBlank()) {
      item.put(field, AttributeValue.fromS(value));
    }
  }

  private static List<String> readOptionCodes(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || Boolean.TRUE.equals(value.nul())) return List.of();
    if (value.s() != null) return List.of(value.s());
    return readStringList(item, key);
  }

  private static List<String> readStringList(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.l() == null) return List.of();
    return value.l().stream().map(AttributeValue::s).filter(java.util.Objects::nonNull).toList();
  }
}
