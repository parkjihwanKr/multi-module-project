package com.memecommerce.emoji.port.usecase.snapshot;

import com.memecommerce.emoji.domain.entity.Emoji;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class EmojiSnapshot {
  private final String id;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final String primaryImageKey;
  private final boolean isDerivative;

  public static EmojiSnapshot from(Emoji emoji) {
    return EmojiSnapshot.builder()
        .id(emoji.getId())
        .name(emoji.getName())
        .description(emoji.getDescription())
        .ownerSub(emoji.getOwnerSub())
        .primaryImageKey(emoji.getPrimaryImageKey())
        .isDerivative(emoji.isDerivative())
        .build();
  }
}
