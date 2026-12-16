package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReplacePrimaryEmojiImageRequest {
  private final String sub;
  private final String emojiPackId;
  private final String emojiImageId;
  private final String replacedEmojiImageId;

  @Builder
  private ReplacePrimaryEmojiImageRequest(
      String sub, String emojiPackId, String emojiImageId, String replacedEmojiImageId) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.emojiPackId
        = ValidationAssert.requireNonBlank("emojiPackId", emojiPackId);
    this.emojiImageId
        = ValidationAssert.requireNonBlank("emojiImageId", emojiImageId);
    this.replacedEmojiImageId
        = ValidationAssert.requireNonBlank("replacedEmojiImageId", replacedEmojiImageId);
}

public static ReplacePrimaryEmojiImageRequest of(
      String sub, String emojiPackId, String emojiImageId, String replacedEmojiImageId) {
    return ReplacePrimaryEmojiImageRequest.builder()
        .replacedEmojiImageId(replacedEmojiImageId)
        .sub(sub)
        .emojiPackId(emojiPackId)
        .emojiImageId(emojiImageId)
        .build();
  }
}
