package com.memecommerce.comment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class CommentRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {
    @NotBlank
    @Size(max = 200, message = "댓글 내용은 200자까지 가능합니다.")
    private String content;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchOneDto {
    @NotBlank
    @Size(max = 200, message = "댓글 내용은 200자까지 가능합니다.")
    private String content;
  }
}
