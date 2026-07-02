package com.memecommerce.emoji.entitlement.infra.ddb.constants;

public class EmojiEntitlementOutboxDdbExpressions {
  private EmojiEntitlementOutboxDdbExpressions(){}
  public static final String CONDITION_ID_NOT_EXISTS =
      "attribute_not_exists(" + EmojiEntitlementOutboxDdbTokens.NAME_ID + ")";
  public static final String CONDITION_PENDING =
      EmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + EmojiEntitlementOutboxDdbTokens.VALUE_PENDING;
  public static final String CONDITION_PROCESSING =
      EmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + EmojiEntitlementOutboxDdbTokens.VALUE_PROCESSING;
  public static final String UPDATE_PROCESSING =
      "SET "
          + EmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + EmojiEntitlementOutboxDdbTokens.VALUE_PROCESSING
          + ", "
          + EmojiEntitlementOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + EmojiEntitlementOutboxDdbTokens.VALUE_NOW;
  public static final String UPDATE_DONE =
      "SET "
          + EmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + EmojiEntitlementOutboxDdbTokens.VALUE_DONE
          + ", "
          + EmojiEntitlementOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + EmojiEntitlementOutboxDdbTokens.VALUE_NOW;
  public static final String UPDATE_FAILED =
      "SET "
          + EmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + EmojiEntitlementOutboxDdbTokens.VALUE_FAILED
          + ", "
          + EmojiEntitlementOutboxDdbTokens.NAME_LAST_ERROR
          + " = "
          + EmojiEntitlementOutboxDdbTokens.VALUE_ERROR
          + ", "
          + EmojiEntitlementOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + EmojiEntitlementOutboxDdbTokens.VALUE_NOW;
}
