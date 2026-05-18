package com.memecommerce.reaction.api.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class ReactionRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {
    @NotBlank(message = "targetType is required.")
    private String targetType;
    @NotBlank(message = "targetId is required.")
    private String targetId;
    private String memeEmojiId;
    private String emojiId;

    @AssertTrue(message = "memeEmojiId or emojiId must be selected exclusively.")
    public boolean isExactlyOneEmojiSelected() {
      return hasText(memeEmojiId) ^ hasText(emojiId);
    }

    private static boolean hasText(String value) {
      return value != null && !value.isBlank();
    }
  }
}
