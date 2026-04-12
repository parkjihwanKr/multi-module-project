package com.memecommerce.memeemoji.domain.factory;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.time.Instant;
import java.util.UUID;

public class MemeEmojiFactory {
  public MemeEmoji of(
      String ownerSub,
      String memeId,
      String emojiId,
      String name,
      String description,
      String details,
      Instant now) {
    return MemeEmoji.Builder.builder()
        .id(UUID.randomUUID().toString())
        .ownerSub(ownerSub)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .createdAt(now)
        .updatedAt(now)
        .isDeleted(false)
        .deletedAt(null)
        .reason(null)
        .ver(1L)
        .status(MemeEmojiStatus.PENDING)
        .build();
  }
}
