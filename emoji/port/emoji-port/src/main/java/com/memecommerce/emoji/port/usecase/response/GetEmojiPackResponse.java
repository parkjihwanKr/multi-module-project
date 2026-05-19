package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetEmojiPackResponse {
  private final String id;
  private final String name;
  private final String description;
  private final EmojiStatus status;
  private final String ownerSub;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final List<EmojiImageRef> emojiImageRefs;

  public static GetEmojiPackResponse from(EmojiPack emojiPack) {
    return GetEmojiPackResponse.builder()
        .id(emojiPack.getId())
        .name(emojiPack.getName())
        .description(emojiPack.getDescription())
        .status(emojiPack.getStatus())
        .ownerSub(emojiPack.getOwnerSub())
        .createdAt(emojiPack.getCreatedAt())
        .updatedAt(emojiPack.getUpdatedAt())
        .emojiImageRefs(emojiPack.getEmojiImageRefs())
        .build();
  }
}