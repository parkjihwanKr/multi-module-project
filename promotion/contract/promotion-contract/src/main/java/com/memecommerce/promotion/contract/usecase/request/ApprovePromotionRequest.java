package com.memecommerce.promotion.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApprovePromotionRequest {

  private final String sub;
  private final String role;
  private final String id;
  private final boolean flags;
  private final String cancelReason;

  @Builder
  private ApprovePromotionRequest(
      String sub, String role, String id, boolean flags, String cancelReason) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = validateAdminRole(role);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.flags = flags;
    this.cancelReason =
        flags ? null : ValidationAssert.requireNonBlank("cancelReason", cancelReason);
  }

  public static ApprovePromotionRequest of(String sub, String role, String id) {
    return of(sub, role, id, true, null);
  }

  public static ApprovePromotionRequest of(
      String sub, String role, String id, boolean flags, String cancelReason) {
    return ApprovePromotionRequest.builder()
        .sub(sub)
        .role(role)
        .id(id)
        .flags(flags)
        .cancelReason(cancelReason)
        .build();
  }

  private static String validateAdminRole(String role) {
    String normalized = ValidationAssert.requireNonBlank("role", role).trim().toUpperCase();
    if (!"ADMIN".equals(normalized) && !"ROLE_ADMIN".equals(normalized)) {
      throw new IllegalArgumentException("관리자 권한이 필요합니다.");
    }
    return normalized;
  }
}
