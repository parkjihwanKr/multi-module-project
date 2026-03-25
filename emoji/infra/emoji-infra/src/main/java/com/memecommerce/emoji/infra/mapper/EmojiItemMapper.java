package com.memecommerce.emoji.infra.mapper;

import static com.memecommerce.emoji.infra.constants.EmojiConstants.CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.DELETED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.DESCRIPTION;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.EMOJI_IMAGE_REFS;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.FILE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.IS_DELETED;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.MIME_TYPE;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.NAME;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ORIGINAL_FILENAME;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.OWNER_SUB;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.PRIMARY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.PRIMARY_IMAGE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.SIZE;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.STATUS;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.UPDATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.VER;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/**
 * Emoji <-> DDB 요청/응답의 편의 유틸 파일
 * */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EmojiItemMapper {
  public static Emoji toEmoji(Map<String, AttributeValue> item) {
    // 1) item -> Emoji 변환
    return Emoji.Builder.builder()
        .id(getString(item, ID))
        .name(getString(item, NAME))
        .description(emptyToNull(getString(item, DESCRIPTION)))
        .status(EmojiStatus.from(getString(item, STATUS)))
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

  public static GetSummarizedEmojiResult toGetSummarizedEmojiResult(Map<String, AttributeValue> item) {
    // 1) item -> 요약 결과 변환
    return GetSummarizedEmojiResult.builder()
        .id(getString(item, ID))
        .name(getString(item, NAME))
        .description(getString(item, DESCRIPTION))
        .ownerSub(getString(item, OWNER_SUB))
        .status(getString(item, STATUS))
        .primaryImageKey(getString(item, PRIMARY_IMAGE_KEY))
        .createdAt(getString(item, CREATED_AT))
        .build();
  }

  private static List<EmojiImageRef> toEmojiImageRefs(AttributeValue value) {
    // 1) 이미지 참조 목록이 없으면 빈 리스트 반환
    if (value == null || value.l() == null || value.l().isEmpty()) {
      return List.of();
    }

    // 2) AttributeValue list -> EmojiImageRef list 변환
    return value.l().stream()
        .map(EmojiItemMapper::toEmojiImageRef)
        .toList();
  }

  private static EmojiImageRef toEmojiImageRef(AttributeValue value) {
    // 1) map value 추출
    Map<String, AttributeValue> map = value.m();
    if (map == null || map.isEmpty()) {
      throw new IllegalArgumentException("emojiImageRef 값이 비어 있습니다.");
    }

    // 2) map -> EmojiImageRef 변환
    return EmojiImageRef.Builder.builder()
        .fileKey(getString(map, FILE_KEY))
        .originalFilename(emptyToNull(getString(map, ORIGINAL_FILENAME)))
        .mimeType(emptyToNull(getString(map, MIME_TYPE)))
        .primary(Boolean.TRUE.equals(getBoolean(map, PRIMARY)))
        .size(getLong(map, SIZE))
        .build();
  }

  private static String getString(Map<String, AttributeValue> item, String key) {
    // 1) 문자열 속성 조회
    AttributeValue value = item.get(key);
    if (value == null) {
      return null;
    }
    return value.s();
  }

  private static Boolean getBoolean(Map<String, AttributeValue> item, String key) {
    // 1) 불리언 속성 조회
    AttributeValue value = item.get(key);
    if (value == null || value.bool() == null) {
      return null;
    }
    return value.bool();
  }

  private static Long getLong(Map<String, AttributeValue> item, String key) {
    // 1) 숫자 속성 조회
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.parseLong(value.n());
  }

  private static Instant getInstant(Map<String, AttributeValue> item, String key) {
    // 1) 필수 Instant 조회
    String value = getString(item, key);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("필수 Instant 값이 없습니다. key=" + key);
    }
    return Instant.parse(value);
  }

  private static Instant getInstantOrNull(Map<String, AttributeValue> item, String key) {
    // 1) 선택 Instant 조회
    String value = getString(item, key);
    if (value == null || value.isBlank()) {
      return null;
    }
    return Instant.parse(value);
  }

  private static String emptyToNull(String value) {
    // 1) 빈 문자열은 null 로 정규화
    return value == null || value.isBlank() ? null : value;
  }
}