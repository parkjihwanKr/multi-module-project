package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReplacePrimaryEmojiImageResponse {
  private final String emojiPackId;
  private final String primaryImageId;
  private final String primaryImageKey;

  @Builder
  private ReplacePrimaryEmojiImageResponse(
      String emojiPackId,
      String primaryImageId,
      String primaryImageKey) {
    this.emojiPackId = emojiPackId;
    this.primaryImageId = primaryImageId;
    this.primaryImageKey = primaryImageKey;
  }

  public static ReplacePrimaryEmojiImageResponse from(
      String emojiPackId,
      EmojiImageRef primaryImageRef) {
    return ReplacePrimaryEmojiImageResponse.builder()
        .emojiPackId(emojiPackId)
        .primaryImageId(primaryImageRef.getId())
        .primaryImageKey(primaryImageRef.getFileKey())
        .build();
  }
}
