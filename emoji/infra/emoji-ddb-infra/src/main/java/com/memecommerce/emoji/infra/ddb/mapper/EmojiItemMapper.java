package com.memecommerce.emoji.infra.ddb.mapper;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackCommissionRejectReason;
import com.memecommerce.emoji.domain.entity.EmojiPackRefundReason;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class EmojiItemMapper {
  public static EmojiPack toDomain(Map<String, AttributeValue> item) {
    try {
      return EmojiPack.builder()
          .id(getString(item, EmojiDdbSchema.FIELD_ID))
          .name(getString(item, EmojiDdbSchema.FIELD_NAME))
          .description(emptyToNull(getString(item, EmojiDdbSchema.FIELD_DESCRIPTION)))
          .status(EmojiPackStatus.from(getString(item, EmojiDdbSchema.FIELD_STATUS)))
          .tags(toCatalogTags(item.get(EmojiDdbSchema.FIELD_TAGS)))
          .price(getBigDecimal(item, EmojiDdbSchema.FIELD_PRICE))
          .createdAt(getInstant(item, EmojiDdbSchema.FIELD_CREATED_AT))
          .updatedAt(getInstant(item, EmojiDdbSchema.FIELD_UPDATED_AT))
          .saleStartAt(getInstantOrNull(item, EmojiDdbSchema.FIELD_SALE_START_AT))
          .saleEndAt(getInstantOrNull(item, EmojiDdbSchema.FIELD_SALE_END_AT))
          .isDeleted(Boolean.TRUE.equals(getBoolean(item, EmojiDdbSchema.FIELD_IS_DELETED)))
          .deletedAt(getInstantOrNull(item, EmojiDdbSchema.FIELD_DELETED_AT))
          .ver(getLong(item, EmojiDdbSchema.FIELD_VER))
          .ownerSub(getString(item, EmojiDdbSchema.FIELD_OWNER_SUB))
          .ownerNickname(emptyToNull(getString(item, EmojiDdbSchema.FIELD_OWNER_NICKNAME)))
          .primaryImageKey(emptyToNull(getString(item, EmojiDdbSchema.FIELD_PRIMARY_IMAGE_KEY)))
          .emojiImageRefs(toEmojiImageRefs(item.get(EmojiDdbSchema.FIELD_EMOJI_IMAGE_REFS)))
          .isDerivative(Boolean.TRUE.equals(getBoolean(item, EmojiDdbSchema.FIELD_IS_DERIVATIVE)))
          .searchable(Boolean.TRUE.equals(getBoolean(item, EmojiDdbSchema.FIELD_SEARCHABLE)))
          .searchBoostScore(getLong(item, EmojiDdbSchema.FIELD_SEARCH_BOOST_SCORE))
          .commissionRejectReason(EmojiPackCommissionRejectReason.fromCode(
              getString(item, EmojiDdbSchema.FIELD_COMMISSION_REJECT_REASON)))
          .refundReason(EmojiPackRefundReason.fromCode(
              getString(item, EmojiDdbSchema.FIELD_REFUND_REASON)))
          .build();
    } catch (EmojiCustomException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_STORED_ITEM,
          "Emoji item Attribute 안의 값이 잘못 설정되었습니다.");
    }
  }

  private static List<EmojiImageRef> toEmojiImageRefs(AttributeValue value) {
    if (value == null || value.l() == null || value.l().isEmpty()) {
      return List.of();
    }

    return value.l().stream()
        .map(EmojiItemMapper::toEmojiImageRef)
        .toList();
  }

  private static EmojiImageRef toEmojiImageRef(AttributeValue value) {
    Map<String, AttributeValue> map = value.m();
    if (map == null || map.isEmpty()) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_STORED_ITEM,
          "emojiImageRef must not be empty.");
    }

    try {
      return EmojiImageRef.builder()
          .id(getString(map, EmojiDdbSchema.FIELD_ID))
          .fileId(getString(map, EmojiDdbSchema.FIELD_FILE_ID))
          .fileKey(getString(map, EmojiDdbSchema.FIELD_FILE_KEY))
          .originalFilename(emptyToNull(getString(map, EmojiDdbSchema.FIELD_ORIGINAL_FILENAME)))
          .mimeType(emptyToNull(getString(map, EmojiDdbSchema.FIELD_MIME_TYPE)))
          .primary(Boolean.TRUE.equals(getBoolean(map, EmojiDdbSchema.FIELD_PRIMARY)))
          .status(EmojiImageStatus.from(getString(map, EmojiDdbSchema.FIELD_STATUS)))
          .rejectReason(emptyToNull(getString(map, EmojiDdbSchema.FIELD_REJECT_REASON)))
          .size(getLong(map, EmojiDdbSchema.FIELD_SIZE))
          .build();
    } catch (EmojiCustomException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_STORED_ITEM,
          "invalid emoji image ref attribute value.");
    }
  }

  public static String getString(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null) {
      return null;
    }
    return value.s();
  }

  public static Boolean getBoolean(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.bool() == null) return null;
    return value.bool();
  }

  public static Long getLong(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) return null;

    try {
      return Long.parseLong(value.n());
    } catch (NumberFormatException e) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_STORED_ITEM,
          "파라미터 안의 잘못된 숫자 타입이 설정 되었습니다. key=" + key);
    }
  }

  public static BigDecimal getBigDecimal(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) return null;

    try {
      return new BigDecimal(value.n());
    } catch (NumberFormatException e) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_STORED_ITEM,
          "invalid decimal attribute. key=" + key);
    }
  }

  private static List<CatalogTag> toCatalogTags(AttributeValue value) {
    if (value == null || value.l() == null || value.l().isEmpty()) {
      return List.of();
    }

    return value.l().stream()
        .map(AttributeValue::s)
        .filter(code -> code != null && !code.isBlank())
        .map(CatalogTag::fromCode)
        .toList();
  }

  public static Instant getInstant(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_STORED_ITEM,
          "value 안에 공란이 설정되었습니다. key=" + key);
    }
    Instant instant = toInstant(value);
    if (instant == null) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_STORED_ITEM,
          "Instant 타입으로 설정되어야합니다 또는 공란으로 설정되었습니다. key=" + key);
    }
    return instant;
  }

  public static Instant getInstantOrNull(Map<String, AttributeValue> item, String key) {
    return toInstant(item.get(key));
  }

  public static String getInstantString(Map<String, AttributeValue> item, String key) {
    Instant instant = getInstantOrNull(item, key);
    return instant == null ? null : instant.toString();
  }

  private static Instant toInstant(AttributeValue value) {
    if (value == null) return null;
    try {
      if (value.n() != null && !value.n().isBlank()) {
        return Instant.ofEpochMilli(Long.parseLong(value.n()));
      }
      if (value.s() != null && !value.s().isBlank()) {
        return Instant.parse(value.s());
      }
    } catch (RuntimeException e) {
      throw new EmojiCustomException(
          EmojiExceptionCode.INVALID_STORED_ITEM,
          "잘못된 Instant 타입으로 설정하였습니다.");
    }
    return null;
  }

  public static String emptyToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }

  public static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
