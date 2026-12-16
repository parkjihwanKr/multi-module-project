package com.memecommerce.emoji.port.usecase.decision;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveEmojiPackImageDecision {
  private final String id;
  private final boolean approve;
  private final String rejectReason;

  @Builder
  private ApproveEmojiPackImageDecision(
      String id, Boolean approve, String rejectReason) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    if (approve == null) {
      throw new IllegalArgumentException(
          "imageDecision[" + this.id + "] approve is required");
    }
    this.approve = Boolean.TRUE.equals(approve);
    this.rejectReason = normalizeRejectReason(rejectReason);
    if (!this.approve && this.rejectReason == null) {
      throw new IllegalArgumentException(
          "imageDecision[" + this.id + "] rejectReason is required when approve is false");
    }
  }

  public static ApproveEmojiPackImageDecision of(
      String id, Boolean approve, String rejectReason) {
    return ApproveEmojiPackImageDecision.builder()
        .id(id)
        .approve(approve)
        .rejectReason(rejectReason)
        .build();
  }

  private static String normalizeRejectReason(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
