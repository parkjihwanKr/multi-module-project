package com.memecommerce.emoji.domain.factory;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class EmojiFactory {

  public EmojiPack of(
      String id, String name, String description, String ownerSub, String ownerNickname,
      String primaryImageKey, List<EmojiImageRef> emojiImageRefs, boolean isDerivative,
      List<CatalogTag> tags, BigDecimal price, Instant saleStartAt, Instant saleEndAt,
      boolean searchable, Long searchBoostScore, Instant now) {
    return EmojiPack.builder()
        .id(id)
        .ver(1L)
        .name(name)
        .description(description)
        .previousStatus(null)
        .status(EmojiPackStatus.REVIEW_PENDING)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .tags(tags)
        .price(price)
        .createdAt(now)
        .updatedAt(now)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .isDeleted(false)
        .primaryImageKey(primaryImageKey)
        .emojiImageRefs(emojiImageRefs)
        .isDerivative(isDerivative)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .refundReason(null)
        .build();
  }

  public EmojiImageRef imageRefOf(
      String fileKey, Boolean isPrimary, Long size,
      String originalFilename, String mimeType, String fileId) {
    return EmojiImageRef.builder()
        .id(fileId)
        .fileId(fileId)
        .fileKey(fileKey)
        .primary(isPrimary)
        .size(size)
        .originalFilename(originalFilename)
        .mimeType(mimeType)
        .status(EmojiImageStatus.PENDING)
        .rejectReason(null)
        .build();
  }

  public EmojiImageRef imageRefPrimaryOf(EmojiImageRef imageRef, boolean flags){
    return imageRef.toBuilder().primary(flags).build();
  }
}
