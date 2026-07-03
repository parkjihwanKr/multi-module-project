package com.memecommerce.memeemoji.enetitlement.infra.ddb.factory;

import com.memecommerce.memeemoji.enetitlement.infra.ddb.outbox.MemeEmojiEntitlementOutbox;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementOutboxDdbSchema;
import java.time.Instant;

public class MemeEmojiEntitlementOutboxFactory {
  public MemeEmojiEntitlementOutbox of(
      String orderId,
      String memeEmojiPackId,
      String paymentId,
      String userSub,
      String purchaseIdemKey,
      Instant now){
    return MemeEmojiEntitlementOutbox.builder()
        .id(generateId(orderId, memeEmojiPackId))
        .type(MemeEmojiEntitlementOutboxDdbSchema.TYPE_CREATE_ENTITLEMENT)
        .status(MemeEmojiEntitlementOutboxDdbSchema.STATUS_PENDING)
        .orderId(orderId)
        .memeEmojiPackId(memeEmojiPackId)
        .paymentId(paymentId)
        .userSub(userSub)
        .purchaseIdempotencyKey(purchaseIdemKey)
        .payload(payload(orderId, memeEmojiPackId, paymentId, userSub, purchaseIdemKey))
        .createdAt(now)
        .updatedAt(now)
        .lastError(MemeEmojiEntitlementOutboxDdbSchema.EMPTY)
        .build();
  }

  public MemeEmojiEntitlementOutbox refunding(
      String orderId,
      String memeEmojiPackId,
      String userSub,
      String refundReason,
      String refundIdempotencyKey,
      Instant now) {
    return MemeEmojiEntitlementOutbox.builder()
        .id("MEME_EMOJI_ENTITLEMENT_REFUNDING#" + orderId + "#" + memeEmojiPackId)
        .type(MemeEmojiEntitlementOutboxDdbSchema.TYPE_REFUNDING_ENTITLEMENT)
        .status(MemeEmojiEntitlementOutboxDdbSchema.STATUS_PENDING)
        .orderId(orderId)
        .memeEmojiPackId(memeEmojiPackId)
        .paymentId(refundIdempotencyKey)
        .userSub(userSub)
        .purchaseIdempotencyKey(refundIdempotencyKey)
        .payload(refundPayload(orderId, memeEmojiPackId, userSub, refundReason, refundIdempotencyKey))
        .createdAt(now)
        .updatedAt(now)
        .lastError(MemeEmojiEntitlementOutboxDdbSchema.EMPTY)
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
      String memeEmojiPackId,
      String userSub,
      String refundReason,
      String refundIdemKey) {
    return "{"
        + json("orderId", orderId) + ","
        + json("emojiPackId", memeEmojiPackId) + ","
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

  private String generateId(String orderId, String memeEmojiPackId){
    return "MEME_EMOJI_ENTITLEMENT_CREATE#" + orderId + "#" + memeEmojiPackId;
  }
}
