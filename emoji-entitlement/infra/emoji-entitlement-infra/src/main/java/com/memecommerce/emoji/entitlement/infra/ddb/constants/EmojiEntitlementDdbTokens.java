package com.memecommerce.emoji.entitlement.infra.ddb.constants;

public class EmojiEntitlementDdbTokens {
  public static final String NAME_ID = "#id";
  public static final String NAME_ORDER_ID = "#orderId";
  public static final String NAME_IDEMPOTENCY_KEY = "#idempotencyKey";
  public static final String NAME_USER_SUB_STATUS = "#userSubStatus";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_REFUND_REQUESTED_AT = "#refundRequestedAt";
  public static final String NAME_REFUNDED_AT = "#refundedAt";
  public static final String NAME_REFUND_REASON = "#refundReason";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";

  public static final String VALUE_ORDER_ID = ":orderId";
  public static final String VALUE_IDEMPOTENCY_KEY = ":idempotencyKey";
  public static final String VALUE_USER_SUB_STATUS = ":userSubStatus";
  public static final String VALUE_OWNED = ":owned";
  public static final String VALUE_REFUNDING = ":refunding";
  public static final String VALUE_REFUNDED = ":refunded";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_USER_STATUS = ":userStatus";
  public static final String VALUE_REASON = ":reason";
  public static final String VALUE_NOW = ":now";
  public static final String VALUE_ONE = ":one";
}
