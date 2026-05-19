package com.memecommerce.reaction.api.dto;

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
    @NotBlank(message = "targetType은 필수 입력란입니다.")
    private String targetType;
    @NotBlank(message = "targetId은 필수 입력란입니다.")
    private String targetId;
    private String memeEmojiId;
    private String emojiId;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchOneDto {
    @NotBlank(message = "targetType은 필수 입력란입니다.")
    private String targetType;
    @NotBlank(message = "targetId은 필수 입력란입니다.")
    private String targetId;
    private String memeEmojiId;
    private String emojiId;
  }
}
