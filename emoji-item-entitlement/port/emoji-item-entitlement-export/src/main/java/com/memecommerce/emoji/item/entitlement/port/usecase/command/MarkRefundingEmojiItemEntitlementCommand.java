package com.memecommerce.emoji.item.entitlement.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;

public record MarkRefundingEmojiItemEntitlementCommand(
    String orderId, String userSub, String itemType, String idempotencyKey, String refundReason) {
  public MarkRefundingEmojiItemEntitlementCommand {
    orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    itemType = ValidationAssert.requireNonBlank("itemType", itemType);
    idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    refundReason = ValidationAssert.requireNonBlank("refundReason", refundReason);
  }
}
