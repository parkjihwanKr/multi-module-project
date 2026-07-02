package com.memecommerce.memeemoji.enetitlement.infra.ddb.schema;

public class MemeEmojiEntitlementDdbSchema {
  public static final String FIELD_ID = "id";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_USER_SUB_STATUS = "userSubStatus";
  public static final String FIELD_MEME_EMOJI_PACK_ID = "memeEmojiPackId";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_PAYMENT_ID = "paymentId";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PURCHASED_AT = "purchasedAt";
  public static final String FIELD_REFUND_REQUESTED_AT = "refundRequestedAt";
  public static final String FIELD_REFUNDED_AT = "refundedAt";
  public static final String FIELD_REFUND_REASON = "refundReason";
  public static final String FIELD_PURCHASE_IDEMPOTENCY_KEY = "purchaseIdempotencyKey";
  public static final String FIELD_REFUND_IDEMPOTENCY_KEY = "refundIdempotencyKey";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";

  public static final String INDEX_USER_SUB_STATUS_PURCHASED_AT =
      "userSubStatusPurchasedAtIndex";
}
