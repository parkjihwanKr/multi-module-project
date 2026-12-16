package com.memecommerce.emoji.item.entitlement.infra.ddb.schema;

public class EmojiItemEntitlementDdbSchema {
  public static final String INDEX_USER_SUB_STATUS_PURCHASED_AT =
      "userSubStatusPurchasedAtIndex";
  public static final String INDEX_USER_SUB_STATUS_TYPE_PURCHASED_AT =
      "userSubStatusTypePurchasedAtIndex";

  public static final String FIELD_ID = "id";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_USER_SUB_STATUS = "userSubStatus";
  public static final String FIELD_USER_SUB_STATUS_TYPE = "userSubStatusType";
  public static final String FIELD_ITEM_TYPE = "itemType";
  public static final String FIELD_ITEM_ID = "itemId";
  public static final String FIELD_ENTITLEMENT_ID = "entitlementId";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_PAYMENT_ID = "paymentId";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_NAME = "name";
  public static final String FIELD_DESCRIPTION = "description";
  public static final String FIELD_PRIMARY_IMAGE_KEY = "primaryImageKey";
  public static final String FIELD_EMOJI_ITEM_COVER_IMAGE_KEY = "emojiItemCoverImageKey";
  public static final String FIELD_EMOJI_ITEM_IMAGE_KEY_LIST = "emojiItemImageKeyList";
  public static final String FIELD_IS_DERIVATIVE = "isDerivative";
  public static final String FIELD_OWNER_SUB = "ownerSub";
  public static final String FIELD_OWNER_NICKNAME = "ownerNickname";
  public static final String FIELD_PURCHASED_AT = "purchasedAt";
  public static final String FIELD_REFUND_REQUESTED_AT = "refundRequestedAt";
  public static final String FIELD_REFUNDED_AT = "refundedAt";
  public static final String FIELD_PURCHASE_IDEMPOTENCY_KEY = "purchaseIdempotencyKey";
  public static final String FIELD_REFUND_IDEMPOTENCY_KEY = "refundIdempotencyKey";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";
}
