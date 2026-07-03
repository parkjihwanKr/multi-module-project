package com.memecommerce.emoji.entitlement.infra.ddb.schema;

public class EmojiEntitlementOutboxDdbSchema {
  private EmojiEntitlementOutboxDdbSchema(){}
  public static final String FIELD_ID = "id";
  public static final String FIELD_TYPE = "type";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_EMOJI_PACK_ID = "emojiPackId";
  public static final String FIELD_PAYMENT_ID = "paymentId";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_PURCHASE_IDEMPOTENCY_KEY = "purchaseIdempotencyKey";
  public static final String FIELD_PAYLOAD = "payload";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_LAST_ERROR = "lastError";

  public static final String TYPE_CREATE_ENTITLEMENT = "EMOJI_ENTITLEMENT_CREATE";
  public static final String TYPE_REFUNDING_ENTITLEMENT = "EMOJI_ENTITLEMENT_REFUNDING";
  public static final String STATUS_PENDING = "PENDING";
  public static final String STATUS_PROCESSING = "PROCESSING";
  public static final String STATUS_DONE = "DONE";
  public static final String STATUS_FAILED = "FAILED";
  public static final String EMPTY = "";
}
