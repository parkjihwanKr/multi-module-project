package com.memecommerce.promotion.api.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class PromotionRequestDto {
  private static final String ISO_INSTANT_PATTERN =
      "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,9})?Z$";
  private static final String DECIMAL_PATTERN = "^(0|[1-9]\\d*)(\\.\\d+)?$";

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RegisterDto {
    @NotBlank(message = "상품 ID는 필수입니다.")
    @Size(max = 64, message = "상품 ID는 64자 이하여야 합니다.")
    private String targetType;

    @NotBlank(message = "프로모션 대상 ID는 필수입니다.")
    @Size(max = 64, message = "프로모션 대상 ID는 64자 이하여야 합니다.")
    private String targetId;

    @NotBlank(message = "대상 상품 판매 상태는 필수입니다.")
    @Pattern(regexp = "^(ON_SALE|COMING_SOON)$", message = "대상 상품 판매 상태는 ON_SALE 또는 COMING_SOON이어야 합니다.")
    private String targetStatus;

    @NotBlank(message = "대상 상품 판매 시작 일시는 필수입니다.")
    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "대상 상품 판매 시작 일시는 ISO-8601 UTC 형식이어야 합니다.")
    private String targetSaleStartAt;

    @NotBlank(message = "대상 상품 판매 종료 일시는 필수입니다.")
    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "대상 상품 판매 종료 일시는 ISO-8601 UTC 형식이어야 합니다.")
    private String targetSaleEndAt;

    @NotBlank(message = "프로모션 타입은 필수입니다.")
    @Size(max = 32, message = "프로모션 타입은 32자 이하여야 합니다.")
    private String type;

    @Size(max = 80, message = "프로모션 제목은 80자 이하여야 합니다.")
    private String title;

    @Size(max = 1000, message = "프로모션 설명은 1000자 이하여야 합니다.")
    private String description;

    @NotBlank(message = "프로모션 비용은 필수입니다.")
    @Pattern(regexp = DECIMAL_PATTERN, message = "프로모션 비용은 0 이상의 숫자 형식이어야 합니다.")
    private String promotionFee;

    @NotBlank(message = "프로모션 시작 일시는 필수입니다.")
    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "프로모션 시작 일시는 ISO-8601 UTC 형식이어야 합니다.")
    private String startAt;

    @NotBlank(message = "프로모션 종료 일시는 필수입니다.")
    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "프로모션 종료 일시는 ISO-8601 UTC 형식이어야 합니다.")
    private String endAt;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchDto {
    @Size(max = 32, message = "프로모션 상태는 32자 이하여야 합니다.")
    private String status;

    @Size(max = 32, message = "프로모션 취소 사유는 32자 이하여야 합니다.")
    private String cancelReason;

    @Size(max = 80, message = "프로모션 제목은 80자 이하여야 합니다.")
    private String title;

    @Size(max = 1000, message = "프로모션 설명은 1000자 이하여야 합니다.")
    private String description;

    @Pattern(regexp = DECIMAL_PATTERN, message = "프로모션 비용은 0 이상의 숫자 형식이어야 합니다.")
    private String promotionFee;

    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "프로모션 시작 일시는 ISO-8601 UTC 형식이어야 합니다.")
    private String startAt;

    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "프로모션 종료 일시는 ISO-8601 UTC 형식이어야 합니다.")
    private String endAt;

    @AssertTrue(message = "수정할 프로모션 필드가 최소 1개 이상 필요합니다.")
    public boolean hasPatchField() {
      return status != null
          || title != null
          || description != null
          || promotionFee != null
          || startAt != null
          || endAt != null
          || cancelReason != null;
    }
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RejectDto {
    @NotBlank(message = "프로모션 거절 사유는 필수입니다.")
    private String cancelReason;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RefundDto {
    @NotBlank(message = "환불 사유는 필수입니다.")
    @Size(max = 32, message = "환불 사유는 32자 이하여야 합니다.")
    private String cancelReason;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ConfirmPaymentDto {
    @NotBlank(message = "결제 키는 필수입니다.")
    @Size(max = 128, message = "결제 키는 128자 이하여야 합니다.")
    private String paymentKey;

    @NotBlank(message = "결제 금액은 필수입니다.")
    @Pattern(regexp = DECIMAL_PATTERN, message = "결제 금액은 0 이상의 숫자 형식이어야 합니다.")
    private String amount;

    @NotBlank(message = "멱등성 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등성 키는 8자 이상 128자 이하여야 합니다.")
    private String idempotencyKey;

    @Size(max = 3, message = "통화 코드는 3자 이하여야 합니다.")
    private String currency;
  }
}
