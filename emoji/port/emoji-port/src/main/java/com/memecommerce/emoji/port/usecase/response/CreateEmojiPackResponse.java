package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import java.time.Instant;
import java.util.List;
import lombok.Getter;

@Getter
public final class CreateEmojiPackResponse {
  private final String id;
  private final String name;
  private final String description;
  private final EmojiPackStatus status;
  private final String ownerSub;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final List<EmojiImageRef> emojiImageRefs;

  public CreateEmojiPackResponse(
      String id,
      String name,
      String description,
      EmojiPackStatus status,
      String ownerSub,
      Instant createdAt,
      Instant updatedAt,
      List<EmojiImageRef> emojiImageRefs
  ) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.status = status;
    this.ownerSub = ownerSub;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.emojiImageRefs = emojiImageRefs;
  }

  public static CreateEmojiPackResponse from(EmojiPack emojiPack) {
    return new CreateEmojiPackResponse(
        emojiPack.getId(),
        emojiPack.getName(),
        emojiPack.getDescription(),
        emojiPack.getStatus(),
        emojiPack.getOwnerSub(),
        emojiPack.getCreatedAt(),
        emojiPack.getUpdatedAt(),
        emojiPack.getEmojiImageRefs()
    );
  }
}