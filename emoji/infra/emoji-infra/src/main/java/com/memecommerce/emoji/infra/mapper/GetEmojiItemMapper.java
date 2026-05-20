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

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class GetEmojiItemMapper extends EmojiItemMapper {
  public static EmojiPack toEmoji(Map<String, AttributeValue> item) {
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

  public static GetSummarizedEmojiResult toGetSummarizedEmojiResult(Map<String, AttributeValue> item) {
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
    if (value == null || value.l() == null || value.l().isEmpty()) {
      return List.of();
    }

    return value.l().stream()
        .map(GetEmojiItemMapper::toEmojiImageRef)
        .toList();
  }

  private static EmojiImageRef toEmojiImageRef(AttributeValue value) {
    Map<String, AttributeValue> map = value.m();
    if (map == null || map.isEmpty()) {
      throw new IllegalArgumentException("emojiImageRef 媛믪씠 鍮꾩뼱 ?덉뒿?덈떎.");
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
}
