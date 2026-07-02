package com.memecommerce.emoji.entitlement.port.event.export.service.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateEmojiEntitlementOutboxCommand {
  private final String orderId;
  private final String emojiPackId;
  private final String paymentId;
  private final String userSub;
  private final String purchaseIdempotencyKey;

  @Builder
  public CreateEmojiEntitlementOutboxCommand(
      String orderId,
      String emojiPackId,
      String paymentId,
      String userSub,
      String purchaseIdempotencyKey) {
    this.orderId = requireNonBlank("orderId", orderId);
    this.emojiPackId = requireNonBlank("emojiPackId", emojiPackId);
    this.paymentId = requireNonBlank("paymentId", paymentId);
    this.userSub = requireNonBlank("userSub", userSub);
    this.purchaseIdempotencyKey =
        requireNonBlank("purchaseIdempotencyKey", purchaseIdempotencyKey);
  }

  public static CreateEmojiEntitlementOutboxCommand of(
      String orderId,
      String emojiPackId,
      String paymentId,
      String userSub,
      String purchaseIdempotencyKey) {
    return CreateEmojiEntitlementOutboxCommand.builder()
        .orderId(orderId)
        .emojiPackId(emojiPackId)
        .paymentId(paymentId)
        .userSub(userSub)
        .purchaseIdempotencyKey(purchaseIdempotencyKey)
        .build();
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value.trim();
  }
}
