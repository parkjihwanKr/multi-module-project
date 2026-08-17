package com.memecommerce.memeemoji.domain.factory;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class MemeEmojiFactory {
  public MemeEmojiPack of(
      String ownerSub,
      String memeEmojiPackId,
      String memeId,
      String emojiId,
      String emojiIllustrator,
      String name,
      String description,
      String details,
      BigDecimal price,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      List<CatalogTag> tags,
      Boolean searchable,
      Long searchBoostScore,
      Instant saleStartAt,
      Instant saleEndAt,
      Instant now) {
    return MemeEmojiPack.builder()
        .id(memeEmojiPackId)
        .ownerSub(ownerSub)
        .memeId(memeId)
        .emojiId(emojiId)
        .emojiIllustrator(emojiIllustrator)
        .name(name)
        .description(description)
        .details(details)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .price(price)
        .fee(null)
        .createdAt(now)
        .updatedAt(now)
        .isDeleted(false)
        .deletedAt(null)
        .previousStatus(null)
        .draftApprovedByAdmin(false)
        .draftApprovedByIllustrator(false)
        .draftRejected(false)
        .finalApprovedByAdmin(false)
        .finalApprovedByOwner(false)
        .finalRejected(false)
        .cancelReason(null)
        .refundReason(null)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .requestLimit(1)
        .ver(1L)
        .status(MemeEmojiPackStatus.REVIEW_PENDING)
        .build();
  }
}
