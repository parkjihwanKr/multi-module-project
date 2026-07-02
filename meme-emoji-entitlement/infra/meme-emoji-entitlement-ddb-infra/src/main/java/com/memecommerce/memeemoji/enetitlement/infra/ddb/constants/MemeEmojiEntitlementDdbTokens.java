package com.memecommerce.memeemoji.enetitlement.infra.ddb.constants;

public class MemeEmojiEntitlementDdbTokens {
  public static final String NAME_ID = "#id";
  public static final String NAME_ORDER_ID = "#orderId";
  public static final String NAME_PURCHASE_IDEMPOTENCY_KEY = "#purchaseIdempotencyKey";
  public static final String NAME_USER_SUB_STATUS = "#userSubStatus";

  public static final String VALUE_ORDER_ID = ":orderId";
  public static final String VALUE_PURCHASE_IDEMPOTENCY_KEY = ":purchaseIdempotencyKey";
  public static final String VALUE_USER_SUB_STATUS = ":userSubStatus";
}
