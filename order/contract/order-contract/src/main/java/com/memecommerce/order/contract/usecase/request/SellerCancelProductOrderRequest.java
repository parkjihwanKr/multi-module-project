package com.memecommerce.order.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class SellerCancelProductOrderRequest {
  private final String sellerSub;
  private final String role;
  private final String orderId;
  private final String idempotencyKey;
  private final String reason;
  private final String reasonCode;

  @Builder
  private SellerCancelProductOrderRequest(
      String sellerSub,
      String role,
      String orderId,
      String idempotencyKey,
      String reason,
      String reasonCode) {
    this.sellerSub = ValidationAssert.requireNonBlank("sellerSub", sellerSub);
    this.role = ValidationAssert.requireNonBlank("role", role);
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.reason = ValidationAssert.requireNonBlank("reason", reason);
    this.reasonCode = reasonCode == null || reasonCode.isBlank() ? "OUT_OF_STOCK" : reasonCode;
  }

  public static SellerCancelProductOrderRequest of(
      String sellerSub,
      String role,
      String orderId,
      String idempotencyKey,
      String reason,
      String reasonCode) {
    return SellerCancelProductOrderRequest.builder()
        .sellerSub(sellerSub)
        .role(role)
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .reason(reason)
        .reasonCode(reasonCode)
        .build();
  }
}
