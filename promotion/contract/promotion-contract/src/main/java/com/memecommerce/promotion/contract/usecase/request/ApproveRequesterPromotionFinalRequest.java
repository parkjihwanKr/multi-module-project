package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveRequesterPromotionFinalRequest {
  private final String sub;
  private final String role;
  private final String id;
  private final boolean flags;
  private final String rejectReason;
  private final String rejectReasonDetail;

  @Builder
  public ApproveRequesterPromotionFinalRequest(
      String sub,
      String role,
      String id,
      boolean flags,
      String rejectReason,
      String rejectReasonDetail) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = role;
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.flags = flags;
    this.rejectReason =
        flags ? null : ValidationAssert.requireNonBlank("rejectReason", rejectReason);
    this.rejectReasonDetail = validateRejectReasonDetail(flags, rejectReasonDetail);
  }

  public static ApproveRequesterPromotionFinalRequest of(
      String sub,
      String role,
      String id,
      boolean flags,
      String rejectReason,
      String rejectReasonDetail) {
    return ApproveRequesterPromotionFinalRequest.builder()
        .sub(sub)
        .role(role)
        .id(id)
        .flags(flags)
        .rejectReason(rejectReason)
        .rejectReasonDetail(rejectReasonDetail)
        .build();
  }

  private static String validateRejectReasonDetail(boolean flags, String rejectReasonDetail) {
    if (flags) return null;
    String detail =
        ValidationAssert.requireNonBlank("rejectReasonDetail", rejectReasonDetail).trim();
    if (detail.length() > 500) {
      throw new IllegalArgumentException("rejectReasonDetail은 500자 이하여야 합니다.");
    }
    return detail;
  }
}
