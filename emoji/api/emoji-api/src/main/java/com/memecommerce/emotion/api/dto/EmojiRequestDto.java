package com.memecommerce.emotion.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

public final class EmojiRequestDto {
  private static final String PRICE_PATTERN = "^(0|[1-9]\\d*)(\\.\\d{1,2})?$";
  private EmojiRequestDto() {}

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PatchOneDto {

    @Size(max = 20, message = "이모지 팩 이름은 20자 이하여야 합니다.")
    private final String name;

    @Size(max = 100, message = "이모지 팩 설명은 100자 이하여야 합니다.")
    private final String description;

    @Valid
    @Size(min = 1, max = 10, message = "이모지 이미지는 1개 이상 10개 이하여야 합니다.")
    private final List<ImageDto> images;

    private final Boolean isDerivative;

    @Size(max = 3, message = "태그는 최대 3개까지 입력할 수 있습니다.")
    private final List<
        @NotBlank(message = "태그에는 빈 값을 입력할 수 없습니다.")
        @Size(max = 20, message = "각 태그는 20자 이하여야 합니다.")
            String> tags;

    @NotNull(message = "판매 시작일은 필수입니다.")
    private final String saleStartAt;

    @NotNull(message = "판매 종료일은 필수입니다.")
    private final String saleEndAt;

    private final Boolean searchable;

    @Pattern(
        regexp = PRICE_PATTERN,
        message = "가격은 0 이상의 숫자이며 소수점 둘째 자리까지만 입력할 수 있습니다."
    )
    private final String price;

    @AssertTrue(message = "대표 이미지는 최대 1개만 지정할 수 있습니다.")
    public boolean isValidPrimaryImageCount() {
      if (images == null || images.isEmpty()) {
        return true;
      }

      long primaryImageCount = images.stream()
          .filter(image -> image != null && Boolean.TRUE.equals(image.getIsPrimary()))
          .count();

      return primaryImageCount <= 1L;
    }

    @AssertTrue(message = "수정할 값을 하나 이상 입력해야 합니다.")
    public boolean hasPatchValue() {
      return hasText(name)
          || hasText(description)
          || images != null
          || isDerivative != null
          || tags != null
          || saleStartAt != null
          || saleEndAt != null
          || searchable != null
          || hasText(price);
    }
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class ReplacePrimaryImageDto {

    @NotBlank(message = "현재 대표 이미지 식별자는 필수입니다.")
    private final String emojiImageId;

    @NotBlank(message = "교체할 대표 이미지 식별자는 필수입니다.")
    private final String replacedEmojiImageId;

    @AssertTrue(message = "현재 이미지와 교체할 이미지는 서로 달라야 합니다.")
    public boolean isDifferentImage() {
      if (!hasText(emojiImageId) || !hasText(replacedEmojiImageId)) {
        return true;
      }

      return !emojiImageId.equals(replacedEmojiImageId);
    }
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class ApprovePackImageDto {

    @NotBlank(message = "이모지 이미지 식별자는 필수입니다.")
    private final String id;

    @NotNull(message = "이미지 승인 여부는 필수입니다.")
    private final Boolean approve;

    @Size(max = 500, message = "반려 사유는 500자 이하여야 합니다.")
    private final String rejectReason;

    @AssertTrue(message = "이미지를 반려하는 경우 반려 사유는 필수입니다.")
    public boolean isValidRejectReason() {
      if (approve == null) {
        return true;
      }

      if (Boolean.FALSE.equals(approve)) {
        return hasText(rejectReason);
      }

      return !hasText(rejectReason);
    }
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class ApprovePackDto {

    @Valid
    @NotNull(message = "승인할 이모지 이미지 목록은 필수입니다.")
    @Size(min = 1, max = 11, message = "승인할 이모지 이미지는 1개 이상 11개 이하여야 합니다.")
    private final List<ApprovePackImageDto> images;
    private final String commissionRejectReason;

    @AssertTrue(message = "중복된 이모지 이미지 식별자가 포함될 수 없습니다.")
    public boolean hasNoDuplicateImageIds() {
      if (images == null || images.isEmpty()) {
        return true;
      }

      List<String> imageIds = images.stream()
          .filter(image -> image != null && hasText(image.getId()))
          .map(ApprovePackImageDto::getId)
          .toList();

      return imageIds.stream().distinct().count() == imageIds.size();
    }
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class ImageDto {

    private final String id;

    @NotBlank(message = "파일 키는 필수입니다.")
    @Size(max = 500, message = "파일 키는 500자 이하여야 합니다.")
    private final String fileKey;

    @NotBlank(message = "원본 파일명은 필수입니다.")
    @Size(max = 255, message = "원본 파일명은 255자 이하여야 합니다.")
    private final String originalFilename;

    @NotBlank(message = "MIME 타입은 필수입니다.")
    @Pattern(
        regexp = "(?i)^image/(png|jpeg|jpg|webp|gif)$",
        message = "PNG, JPEG, JPG, WEBP, GIF 이미지 형식만 허용합니다."
    )
    @JsonAlias({"contentType", "mimeType"})
    private final String mimeType;

    @NotNull(message = "파일 크기는 필수입니다.")
    @Min(value = 1, message = "파일 크기는 1바이트 이상이어야 합니다.")
    @Max(
        value = 10 * 1024 * 1024,
        message = "파일 크기는 10MB 이하여야 합니다."
    )
    private final Long size;

    @NotNull(message = "대표 이미지 여부는 필수입니다.")
    private final Boolean isPrimary;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class RefundOneDto {
    @NotNull(message = "환불 사유 코드는 필수입니다.")
    @NotBlank(message = "환불 사유 코드는 필수입니다.")
    @Size(max = 32, message = "환불 사유 코드는 32자 이하여야 합니다.")
    private final String refundCode;

    @Size(max = 500, message = "환불 사유는 500자 이하여야 합니다.")
    private final String reason;
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
