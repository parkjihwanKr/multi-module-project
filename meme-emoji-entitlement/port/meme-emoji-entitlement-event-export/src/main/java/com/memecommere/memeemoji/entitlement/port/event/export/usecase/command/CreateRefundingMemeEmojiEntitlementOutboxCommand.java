package com.memecommere.memeemoji.entitlement.port.event.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateRefundingMemeEmojiEntitlementOutboxCommand {
  private final String orderId;
  private final String memeEmojiPackId;
  private final String userSub;
  private final String refundReason;
  private final String refundIdempotencyKey;

  @Builder
  private CreateRefundingMemeEmojiEntitlementOutboxCommand(
      String orderId,
      String memeEmojiPackId,
      String userSub,
      String refundReason,
      String refundIdempotencyKey) {
    this.orderId = requireNonBlank("orderId", orderId);
    this.memeEmojiPackId = requireNonBlank("memeEmojiPackId", memeEmojiPackId);
    this.userSub = requireNonBlank("userSub", userSub);
    this.refundReason = requireNonBlank("refundReason", refundReason);
    this.refundIdempotencyKey = requireNonBlank("refundIdempotencyKey", refundIdempotencyKey);
  }

  public static CreateRefundingMemeEmojiEntitlementOutboxCommand of(
      String orderId,
      String memeEmojiPackId,
      String userSub,
      String refundReason,
      String refundIdempotencyKey) {
    return builder()
        .orderId(orderId)
        .memeEmojiPackId(memeEmojiPackId)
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
