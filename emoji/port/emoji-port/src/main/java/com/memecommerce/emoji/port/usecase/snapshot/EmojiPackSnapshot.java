package com.memecommerce.emoji.port.usecase.snapshot;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class EmojiPackSnapshot {
  private final String id;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final String primaryImageKey;
  private final BigDecimal price;
  private final boolean isDerivative;

  public static EmojiPackSnapshot from(EmojiPack emojiPack) {
    return EmojiPackSnapshot.builder()
        .id(emojiPack.getId())
        .name(emojiPack.getName())
        .description(emojiPack.getDescription())
        .ownerSub(emojiPack.getOwnerSub())
        .primaryImageKey(emojiPack.getPrimaryImageKey())
        .price(emojiPack.getPrice())
        .isDerivative(emojiPack.isDerivative())
        .build();
  }
}
