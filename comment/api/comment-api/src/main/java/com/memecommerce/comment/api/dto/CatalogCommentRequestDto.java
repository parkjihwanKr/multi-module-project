package com.memecommerce.comment.api.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.extern.jackson.Jacksonized;

public final class CatalogCommentRequestDto {
  private CatalogCommentRequestDto() {}

  @Getter
  @Builder
  @AllArgsConstructor
  @Jacksonized
  public static final class CreateDto {
    @NotBlank(message = "후기 내용은 필수입니다.")
    @Size(max = 200, message = "후기 내용은 200자 이하여야 합니다.")
    private final String content;

    @NotNull(message = "별점은 필수입니다.")
    @Min(value = 1, message = "별점은 1점 이상이어야 합니다.")
    @Max(value = 5, message = "별점은 5점 이하여야 합니다.")
    private final Integer rating;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @Jacksonized
  public static final class ReplyDto {
    @NotBlank(message = "답글 내용은 필수입니다.")
    @Size(max = 200, message = "답글 내용은 200자 이하여야 합니다.")
    private final String content;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @Jacksonized
  public static final class PatchDto {
    @Size(min = 1, max = 200, message = "후기 내용은 1자 이상 200자 이하여야 합니다.")
    private final String content;

    @Min(value = 1, message = "별점은 1점 이상이어야 합니다.")
    @Max(value = 5, message = "별점은 5점 이하여야 합니다.")
    private final Integer rating;

    @AssertTrue(message = "수정할 값을 하나 이상 입력해야 합니다.")
    public boolean hasPatchValue() { return content != null || rating != null; }
  }
}
