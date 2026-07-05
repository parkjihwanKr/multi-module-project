package com.memecommerce.promotion.port.refund.usecase.command;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchPromotionCommand {

  private final String sub;
  private final String id;
  private final PromotionStatus status;
  private final PromotionStatus expectedStatus;
  private final PromotionStatus previousStatus;
  private final String title;
  private final String description;
  private final BigDecimal promotionFee;
  private final Instant startAt;
  private final Instant endAt;
  private final PromotionCancelReason cancelReason;
  private final String cancelDetailMessage;

  @Builder
  private PatchPromotionCommand(
      String sub,
      String id,
      PromotionStatus status,
      PromotionStatus expectedStatus,
      PromotionStatus previousStatus,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt,
      String cancelReason,
      String cancelDetailMessage
  ) {
    this.sub = sub;
    this.id = id;
    this.status = status;
    this.expectedStatus = expectedStatus;
    this.previousStatus = previousStatus;
    this.title = title;
    this.description = description;
    this.promotionFee = promotionFee;
    this.startAt = startAt;
    this.endAt = endAt;
    this.cancelReason = PromotionCancelReason.from(cancelReason);
    this.cancelDetailMessage = cancelDetailMessage;
  }

  public static PatchPromotionCommand refund(String cancelReason, Promotion before) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(before.getId())
        .status(PromotionStatus.DRAFT_REJECTED)
        .expectedStatus(PromotionStatus.IN_PROGRESS)
        .previousStatus(before.getStatus())
        .cancelReason(cancelReason)
        .build();
  }

  public static PatchPromotionCommand refundCompensationRequired(Promotion before) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(before.getId())
        .status(PromotionStatus.DRAFT_REJECTED)
        .expectedStatus(PromotionStatus.IN_PROGRESS)
        .previousStatus(before.getStatus())
        .cancelReason(PromotionCancelReason.REFUND_FAILED_REQUIRED.getCode())
        .build();
  }
}
