package com.memecommerce.emoji.entitlement.infra.ddb.factory;

import com.memecommerce.emoji.entitlement.infra.ddb.outbox.EmojiEntitlementOutbox;
import com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementOutboxDdbSchema;
import java.time.Instant;

public class EmojiEntitlementOutboxFactory {
  public EmojiEntitlementOutbox of(
      String orderId,
      String emojiPackId,
      String paymentId,
      String userSub,
      String purchaseIdemKey,
      Instant now){
    String outboxId = "EMOJI_ENTITLEMENT_CREATE#" + orderId + "#" + emojiPackId;
    return EmojiEntitlementOutbox.builder()
        .id(outboxId)
        .type(EmojiEntitlementOutboxDdbSchema.TYPE_CREATE_ENTITLEMENT)
        .status(EmojiEntitlementOutboxDdbSchema.STATUS_PENDING)
        .orderId(orderId)
        .emojiPackId(emojiPackId)
        .paymentId(paymentId)
        .userSub(userSub)
        .purchaseIdempotencyKey(purchaseIdemKey)
        .payload(payload(orderId, emojiPackId, paymentId, userSub, purchaseIdemKey))
        .createdAt(now)
        .updatedAt(now)
        .lastError(EmojiEntitlementOutboxDdbSchema.EMPTY)
        .build();
  }

  public EmojiEntitlementOutbox refunding(
      String orderId,
      String emojiPackId,
      String userSub,
      String refundReason,
      String refundIdempotencyKey,
      Instant now) {
    String outboxId = "EMOJI_ENTITLEMENT_REFUNDING#" + orderId + "#" + emojiPackId;
    return EmojiEntitlementOutbox.builder()
        .id(outboxId)
        .type(EmojiEntitlementOutboxDdbSchema.TYPE_REFUNDING_ENTITLEMENT)
        .status(EmojiEntitlementOutboxDdbSchema.STATUS_PENDING)
        .orderId(orderId)
        .emojiPackId(emojiPackId)
        .paymentId(refundIdempotencyKey)
        .userSub(userSub)
        .purchaseIdempotencyKey(refundIdempotencyKey)
        .payload(refundPayload(orderId, emojiPackId, userSub, refundReason, refundIdempotencyKey))
        .createdAt(now)
        .updatedAt(now)
        .lastError(EmojiEntitlementOutboxDdbSchema.EMPTY)
        .build();
  }

  private static String payload(
      String orderId,
      String emojiPackId,
      String paymentId,
      String userSub,
      String purchaseIdemKey) {
    return "{"
        + json("orderId", orderId) + ","
        + json("emojiPackId", emojiPackId) + ","
        + json("paymentId", paymentId) + ","
        + json("userSub", userSub) + ","
        + json("purchaseIdempotencyKey", purchaseIdemKey)
        + "}";
  }

  private static String refundPayload(
      String orderId,
      String emojiPackId,
      String userSub,
      String refundReason,
      String refundIdemKey) {
    return "{"
        + json("orderId", orderId) + ","
        + json("emojiPackId", emojiPackId) + ","
        + json("userSub", userSub) + ","
        + json("refundReason", refundReason) + ","
        + json("refundIdempotencyKey", refundIdemKey)
        + "}";
  }

  private static String json(String name, String value) {
    return "\"" + escape(name) + "\":\"" + escape(value) + "\"";
  }

  private static String escape(String value) {
    if (value == null) return "";
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
  }
}
