package com.memecommerce.promotion.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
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

public class PromotionRequestDto {
  private static final String ISO_INSTANT_PATTERN =
      "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,9})?(Z|[+-]\\d{2}:\\d{2})$";
  private static final String DECIMAL_PATTERN = "^(0|[1-9]\\d*)(\\.\\d+)?$";

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class RegisterDto {
    @Pattern(regexp = "^[1-9][0-9]{0,11}$", message = "타임세일 판매가는 양의 원 단위 정수여야 합니다.")
    private final String timeSaleUnitPrice;
    @Pattern(regexp = "^[1-9][0-9]{0,8}$", message = "판매 한도는 1~999999999 정수여야 합니다.")
    private final String salesLimit;
    @Valid
    @Size(max = 10, message = "타임세일 재고 옵션은 최대 10개입니다.")
    private final List<StockAllocationDto> stockAllocations;

    @NotBlank(message = "프로모션 대상 유형은 필수입니다.")
    @Pattern(
        regexp = "^(PRODUCT|EMOJI|MEME_EMOJI|EMOJI_PACK|MEME_EMOJI_PACK)$",
        message = "프로모션 대상 유형이 올바르지 않습니다.")
    private final String targetType;

    @NotBlank(message = "프로모션 대상 ID는 필수입니다.")
    @Size(max = 64, message = "프로모션 대상 ID는 64자 이하여야 합니다.")
    private final String targetId;

    @NotBlank(message = "프로모션 대상명은 필수입니다.")
    @Size(max = 200, message = "프로모션 대상명은 200자 이하여야 합니다.")
    private final String targetName;

    @NotBlank(message = "대상 상품 판매 상태는 필수입니다.")
    @Pattern(
        regexp = "^(ON_SALE|COMING_SOON)$",
        message = "대상 상품 판매 상태는 ON_SALE 또는 COMING_SOON이어야 합니다.")
    private final String targetStatus;

    @NotBlank(message = "대상 상품 판매 시작 일시는 필수입니다.")
    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "대상 상품 판매 시작 일시는 ISO-8601 형식이어야 합니다.")
    private final String targetSaleStartAt;

    @NotBlank(message = "대상 상품 판매 종료 일시는 필수입니다.")
    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "대상 상품 판매 종료 일시는 ISO-8601 형식이어야 합니다.")
    private final String targetSaleEndAt;

    @NotBlank(message = "프로모션 타입은 필수입니다.")
    @Size(max = 32, message = "프로모션 타입은 32자 이하여야 합니다.")
    private final String type;

    @Size(max = 80, message = "프로모션 제목은 80자 이하여야 합니다.")
    private final String title;

    @Size(max = 1000, message = "프로모션 설명은 1000자 이하여야 합니다.")
    private final String description;

    @NotBlank(message = "프로모션 비용은 필수입니다.")
    @Pattern(regexp = DECIMAL_PATTERN, message = "프로모션 비용은 0 이상의 숫자 형식이어야 합니다.")
    private final String promotionFee;

    @NotBlank(message = "프로모션 시작 일시는 필수입니다.")
    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "프로모션 시작 일시는 ISO-8601 형식이어야 합니다.")
    private final String startAt;

    @NotBlank(message = "프로모션 종료 일시는 필수입니다.")
    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "프로모션 종료 일시는 ISO-8601 형식이어야 합니다.")
    private final String endAt;

    @NotBlank(message = "프로모션 시간대는 필수입니다.")
    @Size(max = 64, message = "프로모션 시간대는 64자 이하여야 합니다.")
    private final String timeZone;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class StockAllocationDto {
    private final String color;
    private final String size;

    @NotNull(message = "행사 배정 수량은 필수입니다.")
    @Min(value = 1, message = "행사 배정 수량은 1 이상이어야 합니다.")
    private final Long quantity;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class PatchDto {
    @NotBlank(message = "프로모션 상태는 필수입니다.")
    @Pattern(
        regexp =
            "^(DRAFT_SUBMITTED|DRAFT_REJECTED|FINALS_REQUESTER_REJECTED|FINALS_ADMIN_REJECTED)$",
        message = "프로모션 상태가 수정 가능한 상태가 아닙니다.")
    private final String status;

    @Size(max = 80, message = "프로모션 제목은 80자 이하여야 합니다.")
    private final String title;

    @Size(max = 1000, message = "프로모션 설명은 1000자 이하여야 합니다.")
    private final String description;

    @Pattern(regexp = DECIMAL_PATTERN, message = "프로모션 비용은 0 이상의 숫자 형식이어야 합니다.")
    private final String promotionFee;

    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "프로모션 시작 일시는 ISO-8601 형식이어야 합니다.")
    private final String startAt;

    @Pattern(regexp = ISO_INSTANT_PATTERN, message = "프로모션 종료 일시는 ISO-8601 형식이어야 합니다.")
    private final String endAt;

    @AssertTrue(message = "수정할 프로모션 필드가 최소 1개 이상 필요합니다.")
    public boolean isPatchFieldPresent() {
      return title != null
          || description != null
          || promotionFee != null
          || startAt != null
          || endAt != null;
    }
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class RejectDto {
    @NotBlank(message = "프로모션 거절 사유는 필수입니다.")
    private final String cancelReason;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class ApproveFinalDto {
    @Valid private final RejectReasonDto rejectReason;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class RejectReasonDto {
    @NotBlank(message = "프로모션 반려 코드는 필수입니다.")
    @Pattern(
        regexp = "^(REQUESTER_IMAGE_NOT_APPROVED|ADMIN_IMAGE_POLICY_VIOLATION)$",
        message = "프로모션 반려 코드가 올바르지 않습니다.")
    private final String code;

    @NotBlank(message = "프로모션 반려 상세 사유는 필수입니다.")
    @Size(max = 500, message = "프로모션 반려 상세 사유는 500자 이하여야 합니다.")
    private final String detail;
  }

  @Getter
  @Jacksonized
  @Builder
  @AllArgsConstructor
  public static class ConfirmPaymentDto {
    @NotBlank(message = "결제 키는 필수입니다.")
    @Size(max = 128, message = "결제 키는 128자 이하여야 합니다.")
    private final String paymentKey;

    @NotBlank(message = "결제 금액은 필수입니다.")
    @Pattern(regexp = DECIMAL_PATTERN, message = "결제 금액은 0 이상의 숫자 형식이어야 합니다.")
    private final String amount;

    @NotBlank(message = "멱등성 키는 필수입니다.")
    @Size(min = 8, max = 128, message = "멱등성 키는 8자 이상 128자 이하여야 합니다.")
    private final String idempotencyKey;

    @Size(max = 3, message = "통화 코드는 3자 이하여야 합니다.")
    private final String currency;
  }
}
