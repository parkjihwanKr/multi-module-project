package com.memecommerce.memeemoji.usecase.snapshot;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import lombok.Builder;
import lombok.Getter;

@Getter
public class MemeEmojiSnapshot {

  private final String id;
  private final String emojiId;
  private final String name;
  private final String description;

  @Builder
  private MemeEmojiSnapshot(String id, String emojiId, String name, String description) {
    this.id = id;
    this.emojiId = emojiId;
    this.name = name;
    this.description = description;
  }
  
  public static MemeEmojiSnapshot from(MemeEmoji memeEmoji){
    return MemeEmojiSnapshot.builder()
        .id(memeEmoji.getId())
        .emojiId(memeEmoji.getEmojiId())
        .name(memeEmoji.getName())
        .description(memeEmoji.getDescription())
        .build();
  }
}
