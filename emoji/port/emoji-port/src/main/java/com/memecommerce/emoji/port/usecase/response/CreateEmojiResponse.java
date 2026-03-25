package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import java.time.Instant;
import java.util.List;
import lombok.Getter;

@Getter
public final class CreateEmojiResponse {
  private final String id;
  private final String name;
  private final String description;
  private final EmojiStatus status;
  private final String ownerSub;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final List<EmojiImageRef> emojiImageRefs;

  public CreateEmojiResponse(
      String id,
      String name,
      String description,
      EmojiStatus status,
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

  public static CreateEmojiResponse from(Emoji emoji) {
    return new CreateEmojiResponse(
        emoji.getId(),
        emoji.getName(),
        emoji.getDescription(),
        emoji.getStatus(),
        emoji.getOwnerSub(),
        emoji.getCreatedAt(),
        emoji.getUpdatedAt(),
        emoji.getEmojiImageRefs()
    );
  }
}