package com.memecommerce.emoji.entitlement.port.event.export.service.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateRefundingEmojiEntitlementOutboxCommand {
  private final String orderId;
  private final String emojiPackId;
  private final String userSub;
  private final String refundReason;
  private final String refundIdempotencyKey;

  @Builder
  private CreateRefundingEmojiEntitlementOutboxCommand(
      String orderId,
      String emojiPackId,
      String userSub,
      String refundReason,
      String refundIdempotencyKey) {
    this.orderId = requireNonBlank("orderId", orderId);
    this.emojiPackId = requireNonBlank("emojiPackId", emojiPackId);
    this.userSub = requireNonBlank("userSub", userSub);
    this.refundReason = requireNonBlank("refundReason", refundReason);
    this.refundIdempotencyKey = requireNonBlank("refundIdempotencyKey", refundIdempotencyKey);
  }

  public static CreateRefundingEmojiEntitlementOutboxCommand of(
      String orderId,
      String emojiPackId,
      String userSub,
      String refundReason,
      String refundIdempotencyKey) {
    return builder()
        .orderId(orderId)
        .emojiPackId(emojiPackId)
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
