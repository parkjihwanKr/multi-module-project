package com.memecommerce.memeemoji.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class MemeEmojiRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {

    @NotBlank(message = "memeId는(은) 필수 입력란입니다.")
    private String memeId;

    @NotBlank(message = "emojiId는(은) 필수 입력란입니다.")
    private String emojiId;

    @NotBlank(message = "name는(은) 필수 입력란입니다.")
    @Size(max = 20, message = "name는(은) 20자 이내로 입력 가능합니다.")
    private String name;

    @Size(max = 100, message = "description는(은) 100자 이내로 입력 가능합니다.")
    private String description;

    @Size(max = 1000, message = "details는(은) 1000자 이내로 입력 가능합니다.")
    private String details;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ApproveDto {
    @NotBlank(message = "status는(은) 필수 입력란입니다.")
    private String status;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RejectOneDto {
    @NotBlank(message = "reason는(은) 필수 입력란입니다.")
    private String reason;
  }
}