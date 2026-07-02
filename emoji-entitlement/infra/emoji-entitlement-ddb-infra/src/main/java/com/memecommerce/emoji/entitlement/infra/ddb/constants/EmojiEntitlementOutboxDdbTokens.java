package com.memecommerce.emoji.entitlement.infra.ddb.constants;

public class EmojiEntitlementOutboxDdbTokens {
  private EmojiEntitlementOutboxDdbTokens(){}
  public static final String NAME_ID = "#id";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_LAST_ERROR = "#lastError";

  public static final String VALUE_PENDING = ":pending";
  public static final String VALUE_PROCESSING = ":processing";
  public static final String VALUE_DONE = ":done";
  public static final String VALUE_FAILED = ":failed";
  public static final String VALUE_NOW = ":now";
  public static final String VALUE_ERROR = ":error";
}
