package com.memecommerce.promotion.port.usecase.command;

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

  public static PatchPromotionCommand of(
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
      String cancelDetailMessage) {
    return PatchPromotionCommand.builder()
        .sub(sub)
        .id(id)
        .status(status)
        .expectedStatus(expectedStatus)
        .previousStatus(previousStatus)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .cancelReason(cancelReason)
        .cancelDetailMessage(cancelDetailMessage)
        .build();
  }

  public static PatchPromotionCommand reject(
      String id, String cancelReason, String userSub, PromotionStatus previousStatus) {
    return PatchPromotionCommand.builder()
        .sub(userSub)
        .id(id)
        .status(PromotionStatus.DRAFT_REJECTED)
        .expectedStatus(PromotionStatus.DRAFT_SUBMITTED)
        .previousStatus(previousStatus)
        .cancelReason(cancelReason)
        .build();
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

  public static PatchPromotionCommand apply(String id, Promotion before) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(id)
        .status(PromotionStatus.PAYMENT_PENDING)
        .expectedStatus(PromotionStatus.DRAFT_SUBMITTED)
        .previousStatus(before.getStatus())
        .build();
  }

  public static PatchPromotionCommand paymentCompleted(Promotion before) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(before.getId())
        .status(PromotionStatus.SCHEDULED)
        .expectedStatus(PromotionStatus.PAYMENT_PENDING)
        .previousStatus(before.getStatus())
        .build();
  }

  public static PatchPromotionCommand paymentFailed(String id){
    return PatchPromotionCommand.builder()
        .id(id)
        .cancelReason(PromotionCancelReason.PAYMENT_FAILED.getCode())
        .build();
  }

  public static PatchPromotionCommand paymentCompensationRequired(
      String id, String cancelDetailMessage){
    return PatchPromotionCommand.builder()
        .id(id)
        .cancelReason(PromotionCancelReason.PAYMENT_FAILED_REQUIRED.getCode())
        .cancelDetailMessage(cancelDetailMessage)
        .build();
  }
}
