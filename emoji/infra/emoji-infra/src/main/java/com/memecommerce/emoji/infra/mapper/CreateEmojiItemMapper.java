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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CreateEmojiItemMapper extends EmojiItemMapper {
  public static Map<String, AttributeValue> toItem(Emoji emoji) {
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(ID, AttributeValue.fromS(emoji.getId()));
    item.put(OWNER_SUB, AttributeValue.fromS(emoji.getOwnerSub()));
    item.put(NAME, AttributeValue.fromS(emoji.getName()));
    item.put(DESCRIPTION, AttributeValue.fromS(nullToEmpty(emoji.getDescription())));
    item.put(STATUS, AttributeValue.fromS(emoji.getStatus().getCode()));
    item.put(CREATED_AT, AttributeValue.fromS(emoji.getCreatedAt().toString()));
    item.put(UPDATED_AT, AttributeValue.fromS(emoji.getUpdatedAt().toString()));
    item.put(IS_DELETED, AttributeValue.builder().bool(emoji.getIsDeleted()).build());

    if (emoji.getVer() != null) {
      item.put(VER, AttributeValue.fromN(String.valueOf(emoji.getVer())));
    }
    if (emoji.getDeletedAt() != null) {
      item.put(DELETED_AT, AttributeValue.fromS(emoji.getDeletedAt().toString()));
    }
    if (emoji.getPrimaryImageKey() != null && !emoji.getPrimaryImageKey().isBlank()) {
      item.put(PRIMARY_IMAGE_KEY, AttributeValue.fromS(emoji.getPrimaryImageKey()));
    }
    if (emoji.getEmojiImageRefs() != null && !emoji.getEmojiImageRefs().isEmpty()) {
      item.put(
          EMOJI_IMAGE_REFS,
          AttributeValue.builder()
              .l(toEmojiImageRefAttributeValues(emoji.getEmojiImageRefs()))
              .build()
      );
    }

    return item;
  }

  private static List<AttributeValue> toEmojiImageRefAttributeValues(List<EmojiImageRef> imageRefs) {
    return imageRefs.stream()
        .map(CreateEmojiItemMapper::toEmojiImageRefAttributeValue)
        .toList();
  }

  private static AttributeValue toEmojiImageRefAttributeValue(EmojiImageRef imageRef) {
    Map<String, AttributeValue> map = new HashMap<>();

    map.put(FILE_KEY, AttributeValue.fromS(imageRef.getFileKey()));
    map.put(ORIGINAL_FILENAME, AttributeValue.fromS(nullToEmpty(imageRef.getOriginalFilename())));
    map.put(MIME_TYPE, AttributeValue.fromS(nullToEmpty(imageRef.getMimeType())));
    map.put(PRIMARY, AttributeValue.builder().bool(Boolean.TRUE.equals(imageRef.isPrimary())).build());

    if (imageRef.getSize() != null) {
      map.put(SIZE, AttributeValue.fromN(String.valueOf(imageRef.getSize())));
    }

    return AttributeValue.builder().m(map).build();
  }
}