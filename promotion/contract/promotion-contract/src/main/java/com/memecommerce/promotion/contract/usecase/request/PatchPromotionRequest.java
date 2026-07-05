package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchPromotionRequest {

  private final String sub;
  private final String id;
  private final String status;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;
  private final String cancelReason;

  @Builder
  private PatchPromotionRequest(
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
        .status(status)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .cancelReason(cancelReason)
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
}
