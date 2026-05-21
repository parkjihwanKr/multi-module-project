package com.memecommerce.emoji.infra.mapper;

import static com.memecommerce.emoji.infra.constants.EmojiConstants.CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.DELETED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.DESCRIPTION;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.EMOJI_IMAGE_REFS;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.FILE_ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.FILE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.IS_DELETED;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.MIME_TYPE;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.NAME;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ORIGINAL_FILENAME;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.OWNER_SUB;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.PRIMARY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.PRIMARY_IMAGE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.REJECT_REASON;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.SIZE;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.STATUS;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.UPDATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.VER;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class EmojiItemMapper {
  public static EmojiPack toDomain(Map<String, AttributeValue> item) {
    return EmojiPack.Builder.builder()
        .id(getString(item, ID))
        .name(getString(item, NAME))
        .description(emptyToNull(getString(item, DESCRIPTION)))
        .status(EmojiPackStatus.from(getString(item, STATUS)))
        .createdAt(getInstant(item, CREATED_AT))
        .updatedAt(getInstant(item, UPDATED_AT))
        .isDeleted(Boolean.TRUE.equals(getBoolean(item, IS_DELETED)))
        .deletedAt(getInstantOrNull(item, DELETED_AT))
        .ver(getLong(item, VER))
        .ownerSub(getString(item, OWNER_SUB))
        .primaryImageKey(emptyToNull(getString(item, PRIMARY_IMAGE_KEY)))
        .emojiImageRefs(toEmojiImageRefs(item.get(EMOJI_IMAGE_REFS)))
        .build();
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
      throw new IllegalArgumentException("emojiImageRef must not be empty.");
    }

    return EmojiImageRef.Builder.builder()
        .id(getString(map, ID))
        .fileId(getString(map, FILE_ID))
        .fileKey(getString(map, FILE_KEY))
        .originalFilename(emptyToNull(getString(map, ORIGINAL_FILENAME)))
        .mimeType(emptyToNull(getString(map, MIME_TYPE)))
        .primary(Boolean.TRUE.equals(getBoolean(map, PRIMARY)))
        .status(EmojiImageStatus.from(getString(map, STATUS)))
        .rejectReason(emptyToNull(getString(map, REJECT_REASON)))
        .size(getLong(map, SIZE))
        .build();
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
    if (value == null || value.bool() == null) {
      return null;
    }
    return value.bool();
  }

  public static Long getLong(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.parseLong(value.n());
  }

  public static Instant getInstant(Map<String, AttributeValue> item, String key) {
    String value = getString(item, key);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("required Instant is missing. key=" + key);
    }
    return Instant.parse(value);
  }

  public static Instant getInstantOrNull(Map<String, AttributeValue> item, String key) {
    String value = getString(item, key);
    if (value == null || value.isBlank()) return null;
    return Instant.parse(value);
  }

  public static String emptyToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }

  public static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
