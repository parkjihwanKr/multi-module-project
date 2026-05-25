package com.memecommerce.memeemoji.domain.factory;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class MemeEmojiFactory {
  public MemeEmojiPack of(
      String ownerSub,
      String memeId,
      String emojiId,
      String emojiIllustrator,
      String name,
      String description,
      String details,
      BigDecimal amount,
      BigDecimal price,
      Instant now) {
    return MemeEmojiPack.Builder.builder()
        .id(UUID.randomUUID().toString())
        .ownerSub(ownerSub)
        .memeId(memeId)
        .emojiId(emojiId)
        .emojiIllustrator(emojiIllustrator)
        .name(name)
        .description(description)
        .details(details)
        .memeEmojiImageRefs(List.of())
        .amount(amount)
        .price(price)
        .fee(null)
        .createdAt(now)
        .updatedAt(now)
        .isDeleted(false)
        .deletedAt(null)
        .draftApprovedByAdmin(false)
        .draftApprovedByIllustrator(false)
        .draftRejected(false)
        .finalApprovedByAdmin(false)
        .finalApprovedByOwner(false)
        .finalRejected(false)
        .reason(null)
        .ver(1L)
        .status(MemeEmojiPackStatus.PENDING)
        .build();
  }
}
