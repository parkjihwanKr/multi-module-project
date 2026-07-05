package com.memecommerce.promotion.infra.ddb.schema;

public final class PromotionOutboxDdbSchema {
  private PromotionOutboxDdbSchema() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_TYPE = "type";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_PROMOTION_ID = "promotionId";
  public static final String FIELD_ORDERED_SUB = "orderedSub";
  public static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String FIELD_QUANTITY = "quantity";
  public static final String FIELD_PAYLOAD = "payload";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_LAST_ERROR = "lastError";

  public static final String TYPE_PROMOTION_PREPARE = "PROMOTION_PREPARE";
  public static final String TYPE_PAYMENT_CONFIRMED = "PROMOTION_PAYMENT_CONFIRMED";

  public static final String STATUS_PENDING = "PENDING";
  public static final String STATUS_PUBLISHED = "PUBLISHED";
  public static final String STATUS_PROCESSING = "PROCESSING";
  public static final String STATUS_DONE = "DONE";
  public static final String STATUS_FAILED = "FAILED";

  public static final String EMPTY = "";
}
