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
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public final class EmojiRequestDto {
  private static final String PRICE_PATTERN = "^(0|[1-9]\\d*)(\\.\\d{1,2})?$";
  private EmojiRequestDto() {}

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {

    @NotBlank(message = "이모지 팩 이름은 필수입니다.")
    @Size(max = 20, message = "이모지 팩 이름은 20자 이하여야 합니다.")
    private String name;

    @NotBlank(message = "이모지 팩 설명은 필수입니다.")
    @Size(max = 100, message = "이모지 팩 설명은 100자 이하여야 합니다.")
    private String description;

    @NotNull(message = "2차 가공 여부는 필수입니다.")
    private Boolean isDerivative;

    @Valid
    @NotNull(message = "커버 이미지는 필수입니다.")
    private ImageDto coverImage;

    @Valid
    @NotNull(message = "이모지 이미지 목록은 필수입니다.")
    @Size(
        min = 1,
        max = 10,
        message = "이모지 이미지는 1개 이상 10개 이하여야 합니다."
    )
    private List<ImageDto> images;

    @Size(max = 3, message = "태그는 최대 3개까지 입력할 수 있습니다.")
    private List<
        @NotBlank(message = "태그에는 빈 값을 입력할 수 없습니다.")
        @Size(max = 20, message = "각 태그는 20자 이하여야 합니다.")
            String> tags;

    @NotNull(message = "판매 시작일은 필수입니다.")
    @NotBlank(message = "판매 시작일은 필수입니다.")
    @Size(max = 35, message = "판매 시작일은 35자 이하여야 합니다.")
    private String saleStartAt;

    @NotNull(message = "판매 종료일은 필수입니다.")
    @NotBlank(message = "판매 종료일은 필수입니다.")
    @Size(max = 35, message = "판매 종료일은 35자 이하여야 합니다.")
    private String saleEndAt;

    @NotNull(message = "검색 노출 여부는 필수입니다.")
    private Boolean searchable;

    @NotBlank(message = "가격은 필수입니다.")
    @Pattern(
        regexp = PRICE_PATTERN,
        message = "가격은 0 이상의 숫자이며 소수점 둘째 자리까지만 입력할 수 있습니다."
    )
    private String price;

    @AssertTrue(message = "대표 이미지는 정확히 1개여야 합니다.")
    public boolean isValidPrimaryImageCount() {
      if (coverImage == null || images == null || images.isEmpty()) {
        return true;
      }
      return Boolean.TRUE.equals(coverImage.getIsPrimary())
          && images.stream().allMatch(image -> image != null && Boolean.FALSE.equals(image.getIsPrimary()));
    }

    @AssertTrue(message = "판매 시작일은 ISO-8601 UTC 형식이어야 합니다.")
    public boolean isSaleStartAtValid() {
      return isValidInstant(saleStartAt);
    }

    @AssertTrue(message = "판매 종료일은 ISO-8601 UTC 형식이어야 합니다.")
    public boolean isSaleEndAtValid() {
      return isValidInstant(saleEndAt);
    }

    @AssertTrue(message = "판매 종료일은 판매 시작일보다 이후여야 합니다.")
    public boolean isSalePeriodValid() {
      if (saleStartAt == null || saleStartAt.isBlank()
          || saleEndAt == null || saleEndAt.isBlank()) {
        return true;
      }

      try {
        return Instant.parse(saleStartAt).isBefore(Instant.parse(saleEndAt));
      } catch (DateTimeParseException exception) {
        return true;
      }
    }

    private static boolean isValidInstant(String value) {
      if (value == null || value.isBlank()) {
        return true;
      }

      try {
        Instant.parse(value);
        return true;
      } catch (DateTimeParseException exception) {
        return false;
      }
    }
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchOneDto {

    @Size(max = 20, message = "이모지 팩 이름은 20자 이하여야 합니다.")
    private String name;

    @Size(max = 100, message = "이모지 팩 설명은 100자 이하여야 합니다.")
    private String description;

    @Valid
    @Size(min = 1, max = 10, message = "이모지 이미지는 1개 이상 10개 이하여야 합니다.")
    private List<ImageDto> images;

    private Boolean isDerivative;

    @Size(max = 3, message = "태그는 최대 3개까지 입력할 수 있습니다.")
    private List<
        @NotBlank(message = "태그에는 빈 값을 입력할 수 없습니다.")
        @Size(max = 20, message = "각 태그는 20자 이하여야 합니다.")
            String> tags;

    @NotNull(message = "판매 시작일은 필수입니다.")
    private String saleStartAt;

    @NotNull(message = "판매 종료일은 필수입니다.")
    private String saleEndAt;

    private Boolean searchable;

    @Pattern(
        regexp = PRICE_PATTERN,
        message = "가격은 0 이상의 숫자이며 소수점 둘째 자리까지만 입력할 수 있습니다."
    )
    private String price;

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
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ReplacePrimaryImageDto {

    @NotBlank(message = "현재 대표 이미지 식별자는 필수입니다.")
    private String emojiImageId;

    @NotBlank(message = "교체할 대표 이미지 식별자는 필수입니다.")
    private String replacedEmojiImageId;

    @AssertTrue(message = "현재 이미지와 교체할 이미지는 서로 달라야 합니다.")
    public boolean isDifferentImage() {
      if (!hasText(emojiImageId) || !hasText(replacedEmojiImageId)) {
        return true;
      }

      return !emojiImageId.equals(replacedEmojiImageId);
    }
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ApprovePackImageDto {

    @NotBlank(message = "이모지 이미지 식별자는 필수입니다.")
    private String id;

    @NotNull(message = "이미지 승인 여부는 필수입니다.")
    private Boolean approve;

    @Size(max = 500, message = "반려 사유는 500자 이하여야 합니다.")
    private String rejectReason;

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
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ApprovePackDto {

    @Valid
    @NotNull(message = "승인할 이모지 이미지 목록은 필수입니다.")
    @Size(min = 1, max = 10, message = "승인할 이모지 이미지는 1개 이상 10개 이하여야 합니다.")
    private List<ApprovePackImageDto> images;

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
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ImageDto {

    private String id;

    @NotBlank(message = "파일 키는 필수입니다.")
    @Size(max = 500, message = "파일 키는 500자 이하여야 합니다.")
    private String fileKey;

    @NotBlank(message = "원본 파일명은 필수입니다.")
    @Size(max = 255, message = "원본 파일명은 255자 이하여야 합니다.")
    private String originalFilename;

    @NotBlank(message = "MIME 타입은 필수입니다.")
    @Pattern(
        regexp = "(?i)^image/(png|jpeg|jpg|webp|gif)$",
        message = "PNG, JPEG, JPG, WEBP, GIF 이미지 형식만 허용합니다."
    )
    @JsonAlias({"contentType", "mimeType"})
    private String mimeType;

    @NotNull(message = "파일 크기는 필수입니다.")
    @Min(value = 1, message = "파일 크기는 1바이트 이상이어야 합니다.")
    @Max(
        value = 10 * 1024 * 1024,
        message = "파일 크기는 10MB 이하여야 합니다."
    )
    private Long size;

    @NotNull(message = "대표 이미지 여부는 필수입니다.")
    private Boolean isPrimary;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RefundOneDto {
    @NotNull(message = "환불 사유 코드는 필수입니다.")
    @NotBlank(message = "환불 사유 코드는 필수입니다.")
    @Size(max = 32, message = "환불 사유 코드는 32자 이하여야 합니다.")
    private String refundCode;

    @Size(max = 500, message = "환불 사유는 500자 이하여야 합니다.")
    private String reason;
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
