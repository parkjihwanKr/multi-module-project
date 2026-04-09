package com.memecommerce.memeemoji.domain.factory;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.time.Instant;

public class MemeEmojiFactory {
  public MemeEmoji of(
      String ownerSub, String memeId, String emojiId,
      String name, String description, String details, Instant now){
    return MemeEmoji.Builder.builder()
        .ownerSub(ownerSub)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .createdAt(now)
        .updatedAt(now)
        .deletedAt(null)
        .ver(1L)
        .status(MemeEmojiStatus.PENDING)
        .build();
  }
}
