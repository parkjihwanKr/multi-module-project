package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiDraftResponse {
  private final String id;
  private final String ownerSub;
  private final String emojiIllustrator;
  private final String status;
  private final String createdAt;

  @Builder
  private CreateMemeEmojiDraftResponse(
      String id,
      String ownerSub,
      String emojiIllustrator,
      MemeEmojiStatus status,
      Instant createdAt) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.emojiIllustrator = emojiIllustrator;
    this.status = status == null ? null : status.getCode();
    this.createdAt = createdAt == null ? null : DateTimeFormatter.ISO_INSTANT.format(createdAt);
  }

  public static CreateMemeEmojiDraftResponse from(MemeEmoji memeEmoji) {
    return CreateMemeEmojiDraftResponse.builder()
        .id(memeEmoji.getId())
        .ownerSub(memeEmoji.getOwnerSub())
        .emojiIllustrator(memeEmoji.getEmojiIllustrator())
        .status(memeEmoji.getStatus())
        .createdAt(memeEmoji.getCreatedAt())
        .build();
  }
}
