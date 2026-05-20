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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CreateEmojiItemMapper extends EmojiItemMapper {
  public static Map<String, AttributeValue> toItem(EmojiPack emojiPack) {
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(ID, AttributeValue.fromS(emojiPack.getId()));
    item.put(OWNER_SUB, AttributeValue.fromS(emojiPack.getOwnerSub()));
    item.put(NAME, AttributeValue.fromS(emojiPack.getName()));
    item.put(DESCRIPTION, AttributeValue.fromS(nullToEmpty(emojiPack.getDescription())));
    item.put(STATUS, AttributeValue.fromS(emojiPack.getStatus().getCode()));
    item.put(CREATED_AT, AttributeValue.fromS(emojiPack.getCreatedAt().toString()));
    item.put(UPDATED_AT, AttributeValue.fromS(emojiPack.getUpdatedAt().toString()));
    item.put(IS_DELETED, AttributeValue.builder().bool(emojiPack.getIsDeleted()).build());

    if (emojiPack.getVer() != null) {
      item.put(VER, AttributeValue.fromN(String.valueOf(emojiPack.getVer())));
    }
    if (emojiPack.getDeletedAt() != null) {
      item.put(DELETED_AT, AttributeValue.fromS(emojiPack.getDeletedAt().toString()));
    }
    if (emojiPack.getPrimaryImageKey() != null && !emojiPack.getPrimaryImageKey().isBlank()) {
      item.put(PRIMARY_IMAGE_KEY, AttributeValue.fromS(emojiPack.getPrimaryImageKey()));
    }
    if (emojiPack.getEmojiImageRefs() != null && !emojiPack.getEmojiImageRefs().isEmpty()) {
      item.put(
          EMOJI_IMAGE_REFS,
          AttributeValue.builder()
              .l(toEmojiImageRefAttributeValues(emojiPack.getEmojiImageRefs()))
              .build()
      );
    }

    return item;
  }

  public static List<AttributeValue> toEmojiImageRefAttributeValues(List<EmojiImageRef> imageRefs) {
    return imageRefs.stream()
        .map(CreateEmojiItemMapper::toEmojiImageRefAttributeValue)
        .toList();
  }

  public static AttributeValue toEmojiImageRefAttributeValue(EmojiImageRef imageRef) {
    Map<String, AttributeValue> map = new HashMap<>();

    map.put(ID, AttributeValue.fromS(imageRef.getId()));
    map.put(FILE_ID, AttributeValue.fromS(imageRef.getFileId()));
    map.put(FILE_KEY, AttributeValue.fromS(imageRef.getFileKey()));
    map.put(ORIGINAL_FILENAME, AttributeValue.fromS(nullToEmpty(imageRef.getOriginalFilename())));
    map.put(MIME_TYPE, AttributeValue.fromS(nullToEmpty(imageRef.getMimeType())));
    map.put(PRIMARY, AttributeValue.builder().bool(Boolean.TRUE.equals(imageRef.isPrimary())).build());
    map.put(
        STATUS,
        AttributeValue.fromS(
            (imageRef.getStatus() == null ? EmojiImageStatus.PENDING : imageRef.getStatus())
                .getCode()));

    if (imageRef.getSize() != null) {
      map.put(SIZE, AttributeValue.fromN(String.valueOf(imageRef.getSize())));
    }
    if (imageRef.getRejectReason() != null && !imageRef.getRejectReason().isBlank()) {
      map.put(REJECT_REASON, AttributeValue.fromS(imageRef.getRejectReason()));
    }

    return AttributeValue.builder().m(map).build();
  }
}
