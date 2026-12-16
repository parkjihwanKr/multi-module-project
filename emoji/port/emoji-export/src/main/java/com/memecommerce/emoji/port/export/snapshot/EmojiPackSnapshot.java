package com.memecommerce.emoji.port.export.snapshot;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import java.math.BigDecimal;
import java.util.List;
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
  private final List<String> imageKeys;
  private final List<EmojiPackImageSnapshot> reactionImages;
  private final BigDecimal price;
  private final boolean isDerivative;

  public static EmojiPackSnapshot from(EmojiPack emojiPack) {
    return EmojiPackSnapshot.builder()
        .id(emojiPack.getId())
        .name(emojiPack.getName())
        .description(emojiPack.getDescription())
        .ownerSub(emojiPack.getOwnerSub())
        .primaryImageKey(emojiPack.getPrimaryImageKey())
        .imageKeys(emojiPack.getEmojiImageRefs().stream().map(ref -> ref.getFileKey()).toList())
        .reactionImages(emojiPack.getEmojiImageRefs().stream()
            .map(image -> EmojiPackImageSnapshot.from(emojiPack, image))
            .filter(EmojiPackImageSnapshot::isAvailableForOwnedReaction)
            .toList())
        .price(emojiPack.getPrice())
        .isDerivative(emojiPack.isDerivative())
        .build();
  }
}
