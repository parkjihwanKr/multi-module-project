package com.memecommerce.order.infra.ddb.constants;

public final class OrderOutboxDdbExpressions {
  private OrderOutboxDdbExpressions() {}

  public static final String CONDITION_ATTRIBUTE_EXISTS_ID_NAME =
      "attribute_exists(" + OrderOutboxDdbTokens.NAME_ID + ")";

  public static final String CONDITION_OUTBOX_PENDING =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME
          + " AND "
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_PENDING;

  public static final String CONDITION_OUTBOX_DONE_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME
          + " AND ("
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_PROCESSING
          + " OR "
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_PENDING
          + " OR "
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_PUBLISHED
          + ")";

  public static final String CONDITION_OUTBOX_RETRY_PROCESSING_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME
          + " AND ("
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_PUBLISHED
          + " OR "
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_PENDING
          + " OR "
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_FAILED
          + ")";

  public static final String UPDATE_SET_OUTBOX_PUBLISHED =
      "SET "
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_PUBLISHED
          + ", "
          + OrderOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + OrderOutboxDdbTokens.VALUE_NOW;

  public static final String UPDATE_SET_OUTBOX_PROCESSING =
      "SET "
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_PROCESSING
          + ", "
          + OrderOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + OrderOutboxDdbTokens.VALUE_NOW;

  public static final String UPDATE_SET_OUTBOX_DONE =
      "SET "
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_DONE
          + ", "
          + OrderOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + OrderOutboxDdbTokens.VALUE_NOW;

  public static final String UPDATE_SET_OUTBOX_FAILED =
      "SET "
          + OrderOutboxDdbTokens.NAME_ST
          + " = "
          + OrderOutboxDdbTokens.VALUE_FAILED
          + ", "
          + OrderOutboxDdbTokens.NAME_LAST_ERROR
          + " = "
          + OrderOutboxDdbTokens.VALUE_ERROR
          + ", "
          + OrderOutboxDdbTokens.NAME_UPDATED_AT
          + " = "
          + OrderOutboxDdbTokens.VALUE_NOW;
}
