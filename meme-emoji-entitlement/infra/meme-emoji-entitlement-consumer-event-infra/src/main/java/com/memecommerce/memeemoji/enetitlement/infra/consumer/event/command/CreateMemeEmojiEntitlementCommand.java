package com.memecommerce.memeemoji.enetitlement.infra.consumer.event.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiEntitlementCommand {
  private final String orderId;
  private final String memeEmojiPackId;
  private final String paymentId;
  private final String userSub;
  private final String purchaseIdempotencyKey;

  @Builder
  public CreateMemeEmojiEntitlementCommand(
      String orderId,
      String memeEmojiPackId,
      String paymentId,
      String userSub,
      String purchaseIdempotencyKey) {
    this.orderId = requireNonBlank("orderId", orderId);
    this.memeEmojiPackId = requireNonBlank("memeEmojiPackId", memeEmojiPackId);
    this.paymentId = requireNonBlank("paymentId", paymentId);
    this.userSub = requireNonBlank("userSub", userSub);
    this.purchaseIdempotencyKey =
        requireNonBlank("purchaseIdempotencyKey", purchaseIdempotencyKey);
  }

  public static CreateMemeEmojiEntitlementCommand of(
      String orderId,
      String memeEmojiPackId,
      String paymentId,
      String userSub,
      String purchaseIdempotencyKey) {
    return CreateMemeEmojiEntitlementCommand.builder()
        .orderId(orderId)
        .memeEmojiPackId(memeEmojiPackId)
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
