package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.port.usecase.decision.ApproveEmojiPackImageDecision;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveEmojiPackRequest {
  private final String id;
  private final String sub;
  private final List<ApproveEmojiPackImageDecision> imageDecisions;
  private final String commissionRejectReason;

  @Builder
  private ApproveEmojiPackRequest(
      String id, String sub, List<ApproveEmojiPackImageDecision> imageDecisions,
      String commissionRejectReason) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    if (imageDecisions == null || imageDecisions.isEmpty())
      throw new IllegalArgumentException("imageDecisions must not be empty");
    this.imageDecisions = imageDecisions;
    this.commissionRejectReason = commissionRejectReason;
  }

  public static ApproveEmojiPackRequest of(
      String id, String sub, List<ApproveEmojiPackImageDecision> imageDecisions) {
    return of(id, sub, imageDecisions, null);
  }

  public static ApproveEmojiPackRequest of(
      String id, String sub, List<ApproveEmojiPackImageDecision> imageDecisions,
      String commissionRejectReason) {
    return ApproveEmojiPackRequest.builder()
        .id(id)
        .sub(sub)
        .imageDecisions(imageDecisions)
        .commissionRejectReason(commissionRejectReason)
        .build();
  }
}
