package com.memecommerce.emoji.entitlement.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundEmojiEntitlementCommand {
  private final String orderId;
  private final String userSub;
  private final String refundReason;
  private final String refundIdempotencyKey;

  @Builder
  private RefundEmojiEntitlementCommand(
      String orderId, String userSub, String refundReason, String refundIdempotencyKey) {
    this.orderId = requireNonBlank("orderId", orderId);
    this.userSub = requireNonBlank("userSub", userSub);
    this.refundReason = requireNonBlank("refundReason", refundReason);
    this.refundIdempotencyKey = requireNonBlank("refundIdempotencyKey", refundIdempotencyKey);
  }

  public static RefundEmojiEntitlementCommand of(
      String orderId, String userSub, String refundReason, String refundIdempotencyKey) {
    return RefundEmojiEntitlementCommand.builder()
        .orderId(orderId)
        .userSub(userSub)
        .refundReason(refundReason)
        .refundIdempotencyKey(refundIdempotencyKey)
        .build();
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value.trim();
  }
}
