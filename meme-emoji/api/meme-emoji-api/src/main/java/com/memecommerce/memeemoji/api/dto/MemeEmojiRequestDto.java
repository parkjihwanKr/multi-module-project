package com.memecommerce.memeemoji.api.dto;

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

public class MemeEmojiRequestDto {

  private static final String PRICE_PATTERN = "^(0|[1-9]\\d*)(\\.\\d{1,2})?$";

  private MemeEmojiRequestDto() {}

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class CreateDraftDto {
    @NotBlank(message = "이모지 팩 ID는 필수입니다.")
    private final String emojiPackId;
    @NotBlank(message = "밈 ID는 필수입니다.")
    private final String memeId;
    @NotBlank(message = "밈모지 설명은 필수입니다.")
    @Size(max = 100, message = "밈모지 설명은 100자 이하여야 합니다.")
    private final String description;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class CreateOneDto {

    @Valid
    @NotNull(message = "이미지 목록은 필수입니다.")
    @Size(min = 1, max = 10, message = "이미지는 최소 1개, 최대 10개까지 등록할 수 있습니다.")
    private final List<ImageOneDto> imageOneDtoList;

    @AssertTrue(message = "대표 이미지는 정확히 1개여야 합니다.")
    public boolean isValidPrimaryImageCount() {
      if (imageOneDtoList == null || imageOneDtoList.isEmpty()) {
        return true;
      }

      long primaryImageCount = imageOneDtoList.stream()
          .filter(image -> image != null && Boolean.TRUE.equals(image.getIsPrimary()))
          .count();

      return primaryImageCount == 1L;
    }

    @Getter
    @Jacksonized
    @Builder
    @AllArgsConstructor
    public static class ImageOneDto {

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
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PatchOneDto {

    @Size(max = 20, message = "밈모지 이름은 20자 이하여야 합니다.")
    private final String name;

    @Size(max = 100, message = "밈모지 설명은 100자 이하여야 합니다.")
    private final String description;

    @Size(max = 1000, message = "상세 설명은 1000자 이하여야 합니다.")
    private final String details;

    @Pattern(
        regexp = PRICE_PATTERN,
        message = "가격은 0 이상의 숫자이며 소수점 둘째 자리까지만 입력할 수 있습니다."
    )
    private final String price;

    @Size(max = 3, message = "태그는 최대 3개까지 입력할 수 있습니다.")
    private final List<
        @Size(max = 20, message = "각 태그는 20자 이하여야 합니다.")
            String> tags;

    private final Boolean searchable;

    private final String saleStartAt;

    private final String saleEndAt;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class ConfirmPaymentDto {

    @NotBlank(message = "주문 ID는 필수입니다.")
    @Size(max = 64, message = "주문 ID는 64자 이하여야 합니다.")
    private final String orderId;

    @NotBlank(message = "결제 키는 필수입니다.")
    @Size(max = 128, message = "결제 키는 128자 이하여야 합니다.")
    private final String paymentKey;

    @NotNull(message = "결제 금액은 필수입니다.")
    private final Long amount;

    @NotBlank(message = "멱등성 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등성 키는 8자 이상 128자 이하여야 합니다.")
    private final String idempotencyKey;

    @Size(max = 3, message = "통화 코드는 3자 이하여야 합니다.")
    private final String currency;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class RejectOneDto {
    @NotBlank(message = "거절 사유는 필수입니다.")
    private final String reason;

    @NotBlank(message = "거절 사유 설명란은 필수입니다.")
    @Size(min = 1, max = 200, message = "거절 사유 설명란은 200자 내로 작성하셔야 합니다.")
    private final String reasonDetails;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class FinalReviewDto {

    @Valid
    @NotNull(message = "이미지 심사 결과 목록은 필수입니다.")
    @Size(min = 1, max = 11, message = "이미지 심사 결과는 최소 1개, 최대 11개까지 입력할 수 있습니다.")
    private final List<FinalImageDecisionDto> imageDecisions;
  }


  /** 요청자의 최종안 1차 승인 입력이다. 상품 공개 정보는 이 시점에 확정한다. */
  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class RequesterFinalReviewDto {

    @NotBlank(message = "밈모지 이름은 필수입니다.")
    @Size(max = 20, message = "밈모지 이름은 20자 이하여야 합니다.")
    private final String name;

    @NotBlank(message = "밈모지 설명은 필수입니다.")
    @Size(max = 100, message = "밈모지 설명은 100자 이하여야 합니다.")
    private final String description;

    @NotBlank(message = "판매 가격은 필수입니다.")
    @Pattern(
        regexp = PRICE_PATTERN,
        message = "가격은 0 이상의 숫자이며 소수점 둘째 자리까지만 입력할 수 있습니다."
    )
    private final String price;

    @NotBlank(message = "판매 시작일은 필수입니다.")
    private final String saleStartAt;

    @NotBlank(message = "판매 종료일은 필수입니다.")
    private final String saleEndAt;

    @NotNull(message = "태그 목록은 필수입니다.")
    @Size(max = 3, message = "태그는 최대 3개까지 입력할 수 있습니다.")
    private final List<@NotBlank(message = "태그에는 빈 값을 입력할 수 없습니다.") String> tags;

    @Valid
    @NotNull(message = "이미지 심사 결과 목록은 필수입니다.")
    @Size(min = 1, max = 11, message = "이미지 심사 결과는 최소 1개, 최대 11개까지 입력할 수 있습니다.")
    private final List<FinalImageDecisionDto> imageDecisions;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class FinalImageDecisionDto {

    @NotBlank(message = "이미지 ID는 필수입니다.")
    private final String imageId;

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
        return rejectReason != null && !rejectReason.isBlank();
      }

      return rejectReason == null || rejectReason.isBlank();
    }
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PatchImageDecisionDto {

    @NotBlank(message = "파일 ID는 필수입니다.")
    @Size(max = 64, message = "파일 ID는 64자 이하여야 합니다.")
    private final String fileId;

    @NotBlank(message = "버킷명은 필수입니다.")
    @Size(max = 255, message = "버킷명은 255자 이하여야 합니다.")
    private final String bucket;

    @NotBlank(message = "파일 키는 필수입니다.")
    @Size(max = 500, message = "파일 키는 500자 이하여야 합니다.")
    private final String key;

    @NotBlank(message = "콘텐츠 타입은 필수입니다.")
    @Pattern(
        regexp = "(?i)^image/(png|jpeg|jpg|webp|gif)$",
        message = "PNG, JPEG, JPG, WEBP, GIF 이미지 형식만 허용합니다."
    )
    @JsonAlias({"contentType", "mimeType"})
    private final String contentType;

    @NotNull(message = "파일 크기는 필수입니다.")
    @Min(value = 1, message = "파일 크기는 1바이트 이상이어야 합니다.")
    @Max(
        value = 10 * 1024 * 1024,
        message = "파일 크기는 10MB 이하여야 합니다."
    )
    private final Long size;

    @NotNull(message = "대표 이미지 여부는 필수입니다.")
    @JsonAlias({"primary", "isPrimary"})
    private final Boolean primary;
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

}
