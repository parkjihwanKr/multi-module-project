package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApprovePromotionFinalRequest {
  private final String sub;
  private final String role;
  private final String id;
  private final boolean flags;
  private final String rejectReason;
  private final String rejectReasonDetail;

  @Builder
  private ApprovePromotionFinalRequest(
      String sub,
      String role,
      String id,
      boolean flags,
      String rejectReason,
      String rejectReasonDetail) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = validateAdminRole(role);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.flags = flags;
    this.rejectReason = validateRejectReason(flags, rejectReason);
    this.rejectReasonDetail = validateRejectReasonDetail(flags, rejectReasonDetail);
  }

  public static ApprovePromotionFinalRequest of(
      String sub,
      String role,
      String id,
      boolean flags,
      String rejectReason,
      String rejectReasonDetail) {
    return ApprovePromotionFinalRequest.builder()
        .sub(sub)
        .role(role)
        .id(id)
        .flags(flags)
        .rejectReason(rejectReason)
        .rejectReasonDetail(rejectReasonDetail)
        .build();
  }

  private static String validateAdminRole(String role) {
    String normalized = ValidationAssert.requireNonBlank("role", role).trim().toUpperCase();
    if (!"ADMIN".equals(normalized) && !"ROLE_ADMIN".equals(normalized)) {
      throw new IllegalArgumentException("관리자 권한이 필요합니다.");
    }
    return normalized;
  }

  private static String validateRejectReason(boolean flags, String rejectReason) {
    if (flags) {
      return null;
    }
    return ValidationAssert.requireNonBlank("rejectReason", rejectReason).trim();
  }

  private static String validateRejectReasonDetail(boolean flags, String rejectReasonDetail) {
    if (flags) {
      return null;
    }
    return ValidationAssert.requireNonBlank("rejectReasonDetail", rejectReasonDetail).trim();
  }
}
