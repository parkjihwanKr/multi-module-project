package com.memecommerce.promotion.api.dto;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class PromotionRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RegisterDto {
    @NotBlank(message = "상품 ID는 필수입니다.")
    @Size(max = 64, message = "상품 ID는 64자 이하여야 합니다.")
    private String productId;

    @NotBlank(message = "프로모션 타입은 필수입니다.")
    @Size(max = 32, message = "프로모션 타입은 32자 이하여야 합니다.")
    private String type;

    @Size(max = 80, message = "프로모션 제목은 80자 이하여야 합니다.")
    private String title;

    @Size(max = 1000, message = "프로모션 설명은 1000자 이하여야 합니다.")
    private String description;

    @NotNull(message = "프로모션 비용은 필수입니다.")
    @DecimalMin(value = "0.0", inclusive = true, message = "프로모션 비용은 0 이상이어야 합니다.")
    private BigDecimal promotionFee;

    @NotNull(message = "프로모션 시작 일시는 필수입니다.")
    @FutureOrPresent(message = "프로모션 시작 일시는 현재 또는 미래여야 합니다.")
    private Instant startAt;

    @NotNull(message = "프로모션 종료 일시는 필수입니다.")
    @Future(message = "프로모션 종료 일시는 미래여야 합니다.")
    private Instant endAt;

    @AssertTrue(message = "프로모션 시작 일시는 종료 일시보다 이전이어야 합니다.")
    public boolean isValidPromotionPeriod() {
      if (startAt == null || endAt == null) {
        return true;
      }
      return startAt.isBefore(endAt);
    }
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

    @DecimalMin(value = "0.0", inclusive = true, message = "프로모션 비용은 0 이상이어야 합니다.")
    private BigDecimal promotionFee;

    @FutureOrPresent(message = "프로모션 시작 일시는 현재 또는 미래여야 합니다.")
    private Instant startAt;

    @Future(message = "프로모션 종료 일시는 미래여야 합니다.")
    private Instant endAt;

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

    @AssertTrue(message = "프로모션 시작 일시는 종료 일시보다 이전이어야 합니다.")
    public boolean isValidPromotionPeriod() {
      if (startAt == null || endAt == null) {
        return true;
      }
      return startAt.isBefore(endAt);
    }
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class RejectDto {
    @NotNull(message = "프로모션 거절 사유는 필수입니다.")
    private PromotionCancelReason cancelReason;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class ConfirmPaymentDto {
    @NotBlank(message = "paymentKey is required")
    @Size(max = 128, message = "paymentKey must be 128 chars or less")
    private String paymentKey;

    @NotNull(message = "amount is required")
    private Long amount;

    @NotBlank(message = "idempotencyKey is required")
    @Size(min = 8, max = 128, message = "idempotencyKey must be between 8 and 128 chars")
    private String idempotencyKey;

    @Size(max = 3, message = "currency must be 3 chars or less")
    private String currency;
  }
}
