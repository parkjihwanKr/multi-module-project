package com.memecommerce.file.infra.outbox.constants;

public final class FileOutboxDdbTokens {

  private FileOutboxDdbTokens() {}

  public static final String NAME_ID = "#id";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_USER_SUB = "#userSub";
  public static final String NAME_PK_LIST = "#pkList";
  public static final String NAME_SK_LIST = "#skList";
  public static final String NAME_REASON = "#reason";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_ATTEMPTS = "#attempts";
  public static final String NAME_NEXT_RETRY_AT = "#nextRetryAt";
  public static final String NAME_LAST_ERROR_MESSAGE = "#lastErrorMessage";

  public static final String VALUE_NEW = ":new";
  public static final String VALUE_PENDING = ":pending";
  public static final String VALUE_PROCESSING = ":processing";
  public static final String VALUE_FAILED = ":failed";
  public static final String VALUE_DONE = ":done";
  public static final String VALUE_ATTEMPTS = ":attempts";
  public static final String VALUE_NEXT_RETRY_AT = ":nextRetryAt";
  public static final String VALUE_LAST_ERROR_MESSAGE = ":lastErrorMessage";
  public static final String VALUE_NOW = ":now";
}
