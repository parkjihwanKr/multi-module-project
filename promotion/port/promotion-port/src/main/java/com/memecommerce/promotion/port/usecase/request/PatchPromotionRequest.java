package com.memecommerce.promotion.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchPromotionRequest {

  private final String sub;
  private final String id;
  private final PromotionStatus status;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;
  private final PromotionCancelReason cancelReason;

  @Builder
  private PatchPromotionRequest(
      String sub,
      String id,
      PromotionStatus status,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt,
      PromotionCancelReason cancelReason
  ) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.status = status;
    this.title = ValidationAssert.trimToNull(title);
    this.description = ValidationAssert.trimToNull(description);
    this.promotionFee = promotionFee;
    this.startAt = startAt;
    this.endAt = endAt;
    this.cancelReason = cancelReason;

    ValidationAssert.requireTrue(hasPatchField(), "수정할 프로모션 필드가 필요합니다.");
    if (this.promotionFee != null) {
      ValidationAssert.requireTrue(
          this.promotionFee.signum() >= 0,
          "promotionFee는 0 이상이어야 합니다.");
    }
    if (this.startAt != null && this.endAt != null) {
      ValidationAssert.requireTrue(
          this.startAt.isBefore(this.endAt),
          "startAt은 endAt보다 이전이어야 합니다.");
    }
  }

  public static PatchPromotionRequest of(
      String sub,
      String id,
      String status,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt,
      String cancelReason
  ) {
    return PatchPromotionRequest.builder()
        .sub(sub)
        .id(id)
        .status(normalizeStatus(status))
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .cancelReason(PromotionCancelReason.from(cancelReason))
        .build();
  }

  private boolean hasPatchField() {
    return status != null
        || title != null
        || description != null
        || promotionFee != null
        || startAt != null
        || endAt != null
        || cancelReason != null;
  }

  private static PromotionStatus normalizeStatus(String status) {
    String normalized = ValidationAssert.trimToNull(status);
    if (normalized == null) {
      return null;
    }

    ValidationAssert.requireTrue(
        PromotionStatus.isValid(normalized),
        "프로모션 상태 값이 올바르지 않습니다.");
    return PromotionStatus.from(normalized);
  }
}
