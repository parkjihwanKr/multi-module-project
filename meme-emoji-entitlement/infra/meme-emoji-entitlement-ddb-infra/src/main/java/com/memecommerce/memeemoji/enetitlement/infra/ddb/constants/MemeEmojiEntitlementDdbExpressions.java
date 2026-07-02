package com.memecommerce.memeemoji.enetitlement.infra.ddb.constants;

public class MemeEmojiEntitlementDdbExpressions {
  public static String conditionCreateIdempotent() {
    return "attribute_not_exists(" + MemeEmojiEntitlementDdbTokens.NAME_ID + ")"
        + " OR ("
        + MemeEmojiEntitlementDdbTokens.NAME_ORDER_ID
        + " = "
        + MemeEmojiEntitlementDdbTokens.VALUE_ORDER_ID
        + " AND "
        + MemeEmojiEntitlementDdbTokens.NAME_PURCHASE_IDEMPOTENCY_KEY
        + " = "
        + MemeEmojiEntitlementDdbTokens.VALUE_PURCHASE_IDEMPOTENCY_KEY
        + ")";
  }

  public static String conditionUserSubStatusEquals() {
    return MemeEmojiEntitlementDdbTokens.NAME_USER_SUB_STATUS
        + " = "
        + MemeEmojiEntitlementDdbTokens.VALUE_USER_SUB_STATUS;
  }
}
