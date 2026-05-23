package com.memecommerce.emoji.port.usecase.snapshot;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import lombok.Builder;
import lombok.Getter;

@Getter
public class EmojiImageSummarySnapshot {
  private final String id;
  private final String name;
  private final String imageKey;

  @Builder
  private EmojiImageSummarySnapshot(String id, String name, String imageKey) {
    this.id = id;
    this.name = name;
    this.imageKey = imageKey;
  }

  public static EmojiImageSummarySnapshot of(String id, String name, String imageKey) {
    return EmojiImageSummarySnapshot.builder()
        .id(id)
        .name(name)
        .imageKey(imageKey)
        .build();
  }

  public static EmojiImageSummarySnapshot from(EmojiPack emojiPack) {
    return EmojiImageSummarySnapshot.builder()
        .id(emojiPack.getId())
        .name(emojiPack.getName())
        .imageKey(emojiPack.getPrimaryImageKey())
        .build();
  }
}
