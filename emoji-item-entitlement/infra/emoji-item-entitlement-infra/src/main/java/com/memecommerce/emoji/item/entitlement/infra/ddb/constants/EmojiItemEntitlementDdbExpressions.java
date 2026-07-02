package com.memecommerce.emoji.item.entitlement.infra.ddb.constants;

public class EmojiItemEntitlementDdbExpressions {
  private EmojiItemEntitlementDdbExpressions() {
  }

  public static String conditionUserSubStatusEquals() {
    return EmojiItemEntitlementDdbTokens.NAME_USER_SUB_STATUS
        + " = "
        + EmojiItemEntitlementDdbTokens.VALUE_USER_SUB_STATUS;
  }

  public static String conditionUserSubStatusTypeEquals() {
    return EmojiItemEntitlementDdbTokens.NAME_USER_SUB_STATUS_TYPE
        + " = "
        + EmojiItemEntitlementDdbTokens.VALUE_USER_SUB_STATUS_TYPE;
  }
}
