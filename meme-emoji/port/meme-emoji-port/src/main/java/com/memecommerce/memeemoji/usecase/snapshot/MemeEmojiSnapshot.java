package com.memecommerce.memeemoji.usecase.snapshot;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import lombok.Builder;
import lombok.Getter;

@Getter
public class MemeEmojiSnapshot {

  private final String id;
  private final String name;
  private final String description;

  @Builder
  private MemeEmojiSnapshot(String id, String name, String description) {
    this.id = id;
    this.name = name;
    this.description = description;
  }
  
  public static MemeEmojiSnapshot from(MemeEmoji memeEmoji){
    return MemeEmojiSnapshot.builder()
        .id(memeEmoji.getId())
        .name(memeEmoji.getName())
        .description(memeEmoji.getDescription())
        .build();
  }
}
