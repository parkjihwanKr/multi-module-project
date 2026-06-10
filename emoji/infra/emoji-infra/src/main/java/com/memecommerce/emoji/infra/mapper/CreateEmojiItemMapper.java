package com.memecommerce.emoji.infra.mapper;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.infra.constants.EmojiDdbConstants;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CreateEmojiItemMapper extends EmojiItemMapper {
  public static Map<String, AttributeValue> toItem(EmojiPack emojiPack) {
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(EmojiDdbConstants.ID, AttributeValue.fromS(emojiPack.getId()));
    item.put(EmojiDdbConstants.OWNER_SUB, AttributeValue.fromS(emojiPack.getOwnerSub()));
    item.put(EmojiDdbConstants.NAME, AttributeValue.fromS(emojiPack.getName()));
    item.put(EmojiDdbConstants.DESCRIPTION, AttributeValue.fromS(nullToEmpty(emojiPack.getDescription())));
    item.put(EmojiDdbConstants.STATUS, AttributeValue.fromS(emojiPack.getStatus().getCode()));
    item.put(EmojiDdbConstants.TAGS, toTagsAttributeValue(emojiPack.getTags()));
    putNumber(item, EmojiDdbConstants.PRICE, emojiPack.getPrice());
    item.put(EmojiDdbConstants.CREATED_AT, instantToEpochMillis(emojiPack.getCreatedAt()));
    item.put(EmojiDdbConstants.UPDATED_AT, instantToEpochMillis(emojiPack.getUpdatedAt()));
    item.put(EmojiDdbConstants.SALE_START_AT, instantToEpochMillis(emojiPack.getSaleStartAt()));
    item.put(EmojiDdbConstants.SALE_END_AT, instantToEpochMillis(emojiPack.getSaleEndAt()));
    item.put(EmojiDdbConstants.IS_DELETED, AttributeValue.builder().bool(emojiPack.getIsDeleted()).build());
    item.put(EmojiDdbConstants.IS_DERIVATIVE, AttributeValue.builder().bool(emojiPack.getIsDerivative()).build());
    item.put(EmojiDdbConstants.SEARCHABLE, AttributeValue.builder().bool(emojiPack.getSearchable()).build());
    item.put(
        EmojiDdbConstants.SEARCH_BOOST_SCORE,
        AttributeValue.fromN(String.valueOf(emojiPack.getSearchBoostScore() == null ? 0L : emojiPack.getSearchBoostScore())));

    if (emojiPack.getVer() != null) {
      item.put(EmojiDdbConstants.VER, AttributeValue.fromN(String.valueOf(emojiPack.getVer())));
    }
    if (emojiPack.getDeletedAt() != null) {
      item.put(EmojiDdbConstants.DELETED_AT, instantToEpochMillis(emojiPack.getDeletedAt()));
    }
    if (emojiPack.getPrimaryImageKey() != null && !emojiPack.getPrimaryImageKey().isBlank()) {
      item.put(EmojiDdbConstants.PRIMARY_IMAGE_KEY, AttributeValue.fromS(emojiPack.getPrimaryImageKey()));
    }
    if (emojiPack.getEmojiImageRefs() != null && !emojiPack.getEmojiImageRefs().isEmpty()) {
      item.put(
          EmojiDdbConstants.EMOJI_IMAGE_REFS,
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

    map.put(EmojiDdbConstants.ID, AttributeValue.fromS(imageRef.getId()));
    map.put(EmojiDdbConstants.FILE_ID, AttributeValue.fromS(imageRef.getFileId()));
    map.put(EmojiDdbConstants.FILE_KEY, AttributeValue.fromS(imageRef.getFileKey()));
    map.put(EmojiDdbConstants.ORIGINAL_FILENAME, AttributeValue.fromS(nullToEmpty(imageRef.getOriginalFilename())));
    map.put(EmojiDdbConstants.MIME_TYPE, AttributeValue.fromS(nullToEmpty(imageRef.getMimeType())));
    map.put(EmojiDdbConstants.PRIMARY, AttributeValue.builder().bool(Boolean.TRUE.equals(imageRef.isPrimary())).build());
    map.put(
        EmojiDdbConstants.STATUS,
        AttributeValue.fromS(
            (imageRef.getStatus() == null ? EmojiImageStatus.PENDING : imageRef.getStatus())
                .getCode()));

    if (imageRef.getSize() != null) {
      map.put(EmojiDdbConstants.SIZE, AttributeValue.fromN(String.valueOf(imageRef.getSize())));
    }
    if (imageRef.getRejectReason() != null && !imageRef.getRejectReason().isBlank()) {
      map.put(EmojiDdbConstants.REJECT_REASON, AttributeValue.fromS(imageRef.getRejectReason()));
    }

    return AttributeValue.builder().m(map).build();
  }

  private static AttributeValue instantToEpochMillis(java.time.Instant instant) {
    return AttributeValue.fromN(String.valueOf(instant.toEpochMilli()));
  }

  private static AttributeValue toTagsAttributeValue(
      List<com.memecommerce.common.domain.catalog.CatalogTag> tags) {
    if (tags == null || tags.isEmpty()) {
      return AttributeValue.fromL(List.of());
    }

    return AttributeValue.fromL(
        tags.stream()
            .map(tag -> AttributeValue.fromS(tag.getCode()))
            .toList());
  }

  private static void putNumber(
      Map<String, AttributeValue> item,
      String key,
      BigDecimal value
  ) {
    if (value != null) {
      item.put(key, AttributeValue.fromN(value.toPlainString()));
    }
  }
}
