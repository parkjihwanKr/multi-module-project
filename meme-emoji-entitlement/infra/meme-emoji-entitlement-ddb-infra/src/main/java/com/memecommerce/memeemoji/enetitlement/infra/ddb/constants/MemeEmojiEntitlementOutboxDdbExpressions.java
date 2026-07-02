package com.memecommerce.memeemoji.enetitlement.infra.ddb.constants;

public class MemeEmojiEntitlementOutboxDdbExpressions {
  public static final String CONDITION_ID_NOT_EXISTS =
      "attribute_not_exists(" + MemeEmojiEntitlementOutboxDdbTokens.NAME_ID + ")";
  public static final String CONDITION_PENDING =
      MemeEmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + MemeEmojiEntitlementOutboxDdbTokens.VALUE_PENDING;
  public static final String CONDITION_PROCESSING =
      MemeEmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + MemeEmojiEntitlementOutboxDdbTokens.VALUE_PROCESSING;
  public static final String UPDATE_PROCESSING =
      "SET "
          + MemeEmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + MemeEmojiEntitlementOutboxDdbTokens.VALUE_PROCESSING
          + ", "
          + MemeEmojiEntitlementOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + MemeEmojiEntitlementOutboxDdbTokens.VALUE_NOW;
  public static final String UPDATE_DONE =
      "SET "
          + MemeEmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + MemeEmojiEntitlementOutboxDdbTokens.VALUE_DONE
          + ", "
          + MemeEmojiEntitlementOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + MemeEmojiEntitlementOutboxDdbTokens.VALUE_NOW;
  public static final String UPDATE_FAILED =
      "SET "
          + MemeEmojiEntitlementOutboxDdbTokens.NAME_STATUS
          + " = "
          + MemeEmojiEntitlementOutboxDdbTokens.VALUE_FAILED
          + ", "
          + MemeEmojiEntitlementOutboxDdbTokens.NAME_LAST_ERROR
          + " = "
          + MemeEmojiEntitlementOutboxDdbTokens.VALUE_ERROR
          + ", "
          + MemeEmojiEntitlementOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + MemeEmojiEntitlementOutboxDdbTokens.VALUE_NOW;
}
