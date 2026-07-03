package com.memecommerce.emoji.entitlement.infra.ddb.constants;

public class EmojiEntitlementDdbExpressions {
  private EmojiEntitlementDdbExpressions() {
  }

  public static String conditionCreateIdempotent() {
    return "attribute_not_exists(" + EmojiEntitlementDdbTokens.NAME_ID + ")"
        + " OR ("
        + EmojiEntitlementDdbTokens.NAME_ORDER_ID
        + " = "
        + EmojiEntitlementDdbTokens.VALUE_ORDER_ID
        + " AND "
        + EmojiEntitlementDdbTokens.NAME_IDEMPOTENCY_KEY
        + " = "
        + EmojiEntitlementDdbTokens.VALUE_IDEMPOTENCY_KEY
        + ")";
  }

  public static String conditionUserSubStatusEquals() {
    return EmojiEntitlementDdbTokens.NAME_USER_SUB_STATUS
        + " = "
        + EmojiEntitlementDdbTokens.VALUE_USER_SUB_STATUS;
  }

  public static String updateMarkRefunding() {
    return "SET "
        + EmojiEntitlementDdbTokens.NAME_STATUS + " = " + EmojiEntitlementDdbTokens.VALUE_STATUS
        + ", " + EmojiEntitlementDdbTokens.NAME_USER_SUB_STATUS + " = "
        + EmojiEntitlementDdbTokens.VALUE_USER_STATUS
        + ", " + EmojiEntitlementDdbTokens.NAME_REFUND_REQUESTED_AT + " = "
        + EmojiEntitlementDdbTokens.VALUE_NOW
        + ", " + EmojiEntitlementDdbTokens.NAME_REFUND_REASON + " = "
        + EmojiEntitlementDdbTokens.VALUE_REASON
        + ", " + EmojiEntitlementDdbTokens.NAME_UPDATED_AT + " = "
        + EmojiEntitlementDdbTokens.VALUE_NOW
        + ", " + EmojiEntitlementDdbTokens.NAME_VER + " = "
        + EmojiEntitlementDdbTokens.NAME_VER + " + " + EmojiEntitlementDdbTokens.VALUE_ONE;
  }

  public static String updateMarkRefunded() {
    return "SET "
        + EmojiEntitlementDdbTokens.NAME_STATUS + " = " + EmojiEntitlementDdbTokens.VALUE_STATUS
        + ", " + EmojiEntitlementDdbTokens.NAME_USER_SUB_STATUS + " = "
        + EmojiEntitlementDdbTokens.VALUE_USER_STATUS
        + ", " + EmojiEntitlementDdbTokens.NAME_REFUNDED_AT + " = "
        + EmojiEntitlementDdbTokens.VALUE_NOW
        + ", " + EmojiEntitlementDdbTokens.NAME_REFUND_REASON + " = "
        + EmojiEntitlementDdbTokens.VALUE_REASON
        + ", " + EmojiEntitlementDdbTokens.NAME_UPDATED_AT + " = "
        + EmojiEntitlementDdbTokens.VALUE_NOW
        + ", " + EmojiEntitlementDdbTokens.NAME_VER + " = "
        + EmojiEntitlementDdbTokens.NAME_VER + " + " + EmojiEntitlementDdbTokens.VALUE_ONE;
  }

  public static String conditionCanMarkRefunding() {
    return EmojiEntitlementDdbTokens.NAME_STATUS + " IN ("
        + EmojiEntitlementDdbTokens.VALUE_OWNED + ", "
        + EmojiEntitlementDdbTokens.VALUE_REFUNDING + ", "
        + EmojiEntitlementDdbTokens.VALUE_REFUNDED + ")";
  }

  public static String conditionCanMarkRefunded() {
    return EmojiEntitlementDdbTokens.NAME_STATUS + " IN ("
        + EmojiEntitlementDdbTokens.VALUE_REFUNDING + ", "
        + EmojiEntitlementDdbTokens.VALUE_REFUNDED + ")";
  }
}
