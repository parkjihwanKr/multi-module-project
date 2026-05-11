package com.memecommerce.promotion.port.usecase.command;

import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.port.usecase.request.ApplyPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.PatchPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.RejectPromotionRequest;
import com.memecommerce.promotion.port.usecase.request.SoftDeleteOrRestorePromotionRequest;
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
      PromotionCancelReason cancelReason,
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
    this.cancelReason = cancelReason;
    this.cancelDetailMessage = cancelDetailMessage;
  }

  public static PatchPromotionCommand from(PatchPromotionRequest request) {
    return PatchPromotionCommand.builder()
        .sub(request.getSub())
        .id(request.getId())
        .status(request.getStatus())
        .expectedStatus(null)
        .previousStatus(null)
        .title(request.getTitle())
        .description(request.getDescription())
        .promotionFee(request.getPromotionFee())
        .startAt(request.getStartAt())
        .endAt(request.getEndAt())
        .cancelReason(request.getCancelReason())
        .build();
  }

  public static PatchPromotionCommand reject(RejectPromotionRequest request, Promotion before) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(request.getId())
        .status(PromotionStatus.REJECTED)
        .expectedStatus(PromotionStatus.REQUESTED)
        .previousStatus(before.getStatus())
        .cancelReason(request.getCancelReason())
        .build();
  }

  public static PatchPromotionCommand apply(ApplyPromotionRequest request, Promotion before) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(request.getId())
        .status(PromotionStatus.ACTIVE)
        .expectedStatus(PromotionStatus.REQUESTED)
        .previousStatus(before.getStatus())
        .build();
  }

  public static PatchPromotionCommand paymentCompleted(Promotion before) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(before.getId())
        .status(PromotionStatus.REQUESTED)
        .expectedStatus(PromotionStatus.PAYMENT_PENDING)
        .previousStatus(before.getStatus())
        .build();
  }

  public static PatchPromotionCommand softDeleteOrRestore(
      Promotion before, SoftDeleteOrRestorePromotionRequest request){
    return PatchPromotionCommand.builder()
        .sub(request.getSub())
        .id(request.getId())
        .status(PromotionStatus.REQUESTED)
        .expectedStatus(
            request.isFlags() ? PromotionStatus.ACTIVE: PromotionStatus.DELETED)
        .previousStatus(before.getStatus())
        .build();
  }

  public static PatchPromotionCommand paymentFailed(String id){
    return PatchPromotionCommand.builder()
        .id(id)
        .cancelReason(PromotionCancelReason.PAYMENT_FAILED)
        .build();
  }

  public static PatchPromotionCommand paymentCompensationRequired(
      String id, String cancelDetailMessage){
    return PatchPromotionCommand.builder()
        .id(id)
        .cancelReason(PromotionCancelReason.PAYMENT_FAILED_REQUIRED)
        .cancelDetailMessage(cancelDetailMessage)
        .build();
  }
}
