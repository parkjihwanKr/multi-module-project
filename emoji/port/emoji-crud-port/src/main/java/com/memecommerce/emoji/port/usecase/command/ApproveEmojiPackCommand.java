package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackCommissionRejectReason;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.usecase.decision.ApproveEmojiPackImageDecision;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveEmojiPackCommand {
  private final String id;
  private final String sub;
  private final EmojiPack before;
  private final List<EmojiImageRef> emojiImageRefs;
  private final List<ApproveEmojiPackImageDecision> imageDecisions;
  private final List<EmojiImageRef> reviewedImageRefs;
  private final EmojiPackStatus nextStatus;
  private final EmojiPackCommissionRejectReason commissionRejectReason;
  private final Long expectedVer;
  private final String catalogPayload;

  @Builder
  private ApproveEmojiPackCommand(
      String id,
      String sub,
      EmojiPack before,
      List<EmojiImageRef> emojiImageRefs,
      List<ApproveEmojiPackImageDecision> imageDecisions,
      List<EmojiImageRef> reviewedImageRefs,
      EmojiPackStatus nextStatus,
      EmojiPackCommissionRejectReason commissionRejectReason,
      Long expectedVer,
      String catalogPayload){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.before = ValidationAssert.requireNonNull("before", before);
    if (emojiImageRefs == null || emojiImageRefs.isEmpty())
      throw new EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_FILE);
    if (imageDecisions == null || imageDecisions.isEmpty())
      throw new EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_DECISIONS);
    if (reviewedImageRefs == null || reviewedImageRefs.isEmpty())
      throw new EmojiCustomException(EmojiExceptionCode.REQUIRED_IMAGE_FILE);
    this.nextStatus = ValidationAssert.requireNonNull("nextStatus", nextStatus);
    if (commissionRejectReason != null && nextStatus != EmojiPackStatus.REJECTED) {
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "commissionRejectReason");
    }
    this.commissionRejectReason = nextStatus == EmojiPackStatus.REJECTED && commissionRejectReason == null
        ? EmojiPackCommissionRejectReason.OTHER
        : commissionRejectReason;
    if (expectedVer == null || expectedVer <= 0L)
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "expectedVer");
    this.catalogPayload = ValidationAssert.requireNonBlank("catalogPayload", catalogPayload);
    this.emojiImageRefs = emojiImageRefs;
    this.imageDecisions = imageDecisions;
    this.reviewedImageRefs = reviewedImageRefs;
    this.expectedVer = expectedVer;
  }

  public static ApproveEmojiPackCommand of(
      String id,
      String sub,
      EmojiPack before,
      List<EmojiImageRef> emojiImageRefs,
      List<ApproveEmojiPackImageDecision> imageDecisions,
      List<EmojiImageRef> reviewedImageRefs,
      EmojiPackStatus nextStatus,
      Long expectedVer,
      String catalogPayload){
    return ApproveEmojiPackCommand.builder()
        .id(id)
        .sub(sub)
        .before(before)
        .emojiImageRefs(emojiImageRefs)
        .imageDecisions(imageDecisions)
        .reviewedImageRefs(reviewedImageRefs)
        .nextStatus(nextStatus)
        .expectedVer(expectedVer)
        .catalogPayload(catalogPayload)
        .build();
  }

  public static ApproveEmojiPackCommand from(
      ApproveEmojiPackRequest request,
      EmojiPack emojiPack,
      List<EmojiImageRef> reviewedImageRefs,
      EmojiPackStatus nextStatus,
      String catalogPayload){
    return ApproveEmojiPackCommand.builder()
        .id(request.getId())
        .sub(request.getSub())
        .before(emojiPack)
        .emojiImageRefs(emojiPack.getEmojiImageRefs())
        .imageDecisions(request.getImageDecisions())
        .reviewedImageRefs(reviewedImageRefs)
        .nextStatus(nextStatus)
        .commissionRejectReason(EmojiPackCommissionRejectReason.fromCode(request.getCommissionRejectReason()))
        .expectedVer(emojiPack.getVer())
        .catalogPayload(catalogPayload)
        .build();
  }
}
