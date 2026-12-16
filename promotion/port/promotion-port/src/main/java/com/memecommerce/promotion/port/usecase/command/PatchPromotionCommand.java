package com.memecommerce.promotion.port.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionCancelReason;
import com.memecommerce.promotion.domain.entity.PromotionRejectReason;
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
  private final PromotionRejectReason rejectReason;
  private final String rejectReasonDetail;
  private final String cancelDetailMessage;
  private final boolean draftPatchOnly;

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
      String rejectReason,
      String rejectReasonDetail,
      String cancelDetailMessage,
      boolean draftPatchOnly) {
    this.sub = sub;
    this.id = id;
    this.status = status;
    this.expectedStatus = expectedStatus;
    this.previousStatus = previousStatus;
    ContentTextAssert.requireTitle("제목", title);
    this.title = title;
    ContentTextAssert.requireDescription("설명", description);
    this.description = description;
    this.promotionFee = promotionFee;
    this.startAt = startAt;
    this.endAt = endAt;
    this.cancelReason = PromotionCancelReason.from(cancelReason);
    this.rejectReason = PromotionRejectReason.from(rejectReason);
    this.rejectReasonDetail = rejectReasonDetail;
    this.cancelDetailMessage = cancelDetailMessage;
    this.draftPatchOnly = draftPatchOnly;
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
      String rejectReason,
      String rejectReasonDetail,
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
        .rejectReason(rejectReason)
        .rejectReasonDetail(rejectReasonDetail)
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

  public static PatchPromotionCommand patchDraft(
      String sub,
      Promotion before,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt) {
    PatchPromotionCommandBuilder builder =
        PatchPromotionCommand.builder()
            .sub(sub)
            .id(before.getId())
            .title(title)
            .description(description)
            .promotionFee(promotionFee)
            .startAt(startAt)
            .endAt(endAt)
            .draftPatchOnly(true);

    if (before.getStatus() == PromotionStatus.DRAFT_REJECTED) {
      builder
          .status(PromotionStatus.DRAFT_SUBMITTED)
          .expectedStatus(PromotionStatus.DRAFT_REJECTED)
          .previousStatus(PromotionStatus.DRAFT_REJECTED);
    } else if (before.getStatus() == PromotionStatus.FINALS_REQUESTER_REJECTED
        || before.getStatus() == PromotionStatus.FINALS_ADMIN_REJECTED) {
      builder
          .status(PromotionStatus.FINALS_PENDING)
          .expectedStatus(before.getStatus())
          .previousStatus(before.getStatus());
    }
    return builder.build();
  }

  public static PatchPromotionCommand patchDraft(
      String sub,
      String id,
      String title,
      String description,
      BigDecimal promotionFee,
      Instant startAt,
      Instant endAt) {
    return PatchPromotionCommand.builder()
        .sub(sub)
        .id(id)
        .title(title)
        .description(description)
        .promotionFee(promotionFee)
        .startAt(startAt)
        .endAt(endAt)
        .draftPatchOnly(true)
        .build();
  }

  public static PatchPromotionCommand refund(String cancelReason, Promotion before) {
    if (before == null || before.getStatus() == null) {
      throw new IllegalArgumentException("환불할 프로모션 상태가 필요합니다.");
    }
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(before.getId())
        .status(PromotionStatus.CANCELLED)
        .expectedStatus(before.getStatus())
        .previousStatus(before.getStatus())
        .cancelReason(cancelReason)
        .build();
  }

  public static PatchPromotionCommand approve(String id, Promotion before) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(id)
        .status(PromotionStatus.PAYMENT_PENDING)
        .expectedStatus(PromotionStatus.DRAFT_SUBMITTED)
        .previousStatus(before.getStatus())
        .build();
  }

  public static PatchPromotionCommand paymentFailed(String id) {
    return PatchPromotionCommand.builder()
        .id(id)
        .cancelReason(PromotionCancelReason.PAYMENT_FAILED.getCode())
        .build();
  }

  public static PatchPromotionCommand paymentCompensationRequired(
      String id, String cancelDetailMessage) {
    return PatchPromotionCommand.builder()
        .id(id)
        .cancelReason(PromotionCancelReason.PAYMENT_FAILED_REQUIRED.getCode())
        .cancelDetailMessage(cancelDetailMessage)
        .build();
  }

  public static PatchPromotionCommand approveFinal(
      String id,
      Promotion before,
      boolean approved,
      String rejectReason,
      String rejectReasonDetail) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(id)
        .status(approved ? PromotionStatus.COMING_SOON : PromotionStatus.FINALS_ADMIN_REJECTED)
        .expectedStatus(PromotionStatus.REQUESTER_APPROVED)
        .previousStatus(before.getStatus())
        .rejectReason(approved ? null : rejectReason)
        .rejectReasonDetail(approved ? null : rejectReasonDetail)
        .build();
  }

  public static PatchPromotionCommand approveRequesterFinal(
      String id,
      Promotion before,
      boolean approved,
      String rejectReason,
      String rejectReasonDetail) {
    return PatchPromotionCommand.builder()
        .sub(before.getUserSub())
        .id(id)
        .status(
            approved
                ? PromotionStatus.REQUESTER_APPROVED
                : PromotionStatus.FINALS_REQUESTER_REJECTED)
        .expectedStatus(PromotionStatus.FINALS_REQUESTER_PENDING)
        .previousStatus(before.getStatus())
        .rejectReason(approved ? null : rejectReason)
        .rejectReasonDetail(approved ? null : rejectReasonDetail)
        .build();
  }
}
