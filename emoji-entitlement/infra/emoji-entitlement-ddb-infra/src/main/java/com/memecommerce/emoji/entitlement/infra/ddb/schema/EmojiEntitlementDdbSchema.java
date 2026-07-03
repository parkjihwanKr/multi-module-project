package com.memecommerce.emoji.entitlement.infra.ddb.schema;

public class EmojiEntitlementDdbSchema {
  public static final String INDEX_USER_SUB_STATUS_PURCHASED_AT =
      "userSubStatusPurchasedAtIndex";

  public static final String FIELD_ID = "id";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_USER_SUB_STATUS = "userSubStatus";
  public static final String FIELD_EMOJI_PACK_ID = "emojiPackId";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_PAYMENT_ID = "paymentId";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PURCHASED_AT = "purchasedAt";
  public static final String FIELD_REFUND_REQUESTED_AT = "refundRequestedAt";
  public static final String FIELD_REFUNDED_AT = "refundedAt";
  public static final String FIELD_REFUND_REASON = "refundReason";
  public static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";
}
