package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetEmojiResponse {
  private final String id;
  private final String name;
  private final String description;
  private final EmojiStatus status;
  private final String ownerSub;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final List<EmojiImageRef> emojiImageRefs;

  public static GetEmojiResponse from(Emoji emoji) {
    return GetEmojiResponse.builder()
        .id(emoji.getId())
        .name(emoji.getName())
        .description(emoji.getDescription())
        .status(emoji.getStatus())
        .ownerSub(emoji.getOwnerSub())
        .createdAt(emoji.getCreatedAt())
        .updatedAt(emoji.getUpdatedAt())
        .emojiImageRefs(emoji.getEmojiImageRefs())
        .build();
  }
}