package com.memecommerce.reaction.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

public class ReactionRequestDto {

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class CreateOneDto {
    @NotBlank(message = "targetType은 필수 입력란입니다.")
    private final String targetType;
    @NotBlank(message = "targetId은 필수 입력란입니다.")
    private final String targetId;
    private final String memeEmojiId;
    private final String emojiId;
    private final String entitlementId;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PatchOneDto {
    @NotBlank(message = "targetType은 필수 입력란입니다.")
    private final String targetType;
    @NotBlank(message = "targetId은 필수 입력란입니다.")
    private final String targetId;
    private final String memeEmojiId;
    private final String emojiId;
  }
}
