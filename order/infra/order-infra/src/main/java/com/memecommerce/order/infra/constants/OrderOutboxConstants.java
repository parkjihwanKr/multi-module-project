package com.memecommerce.order.infra.constants;

public final class OrderOutboxConstants {
  private OrderOutboxConstants() {}

  // DDB attribute keys
  public static final String OUTBOX_ID = "id";     // PK
  public static final String ORDER_ID = "orderId";
  public static final String PRODUCT_ID = "productId";
  public static final String QTY = "qty";
  public static final String ORDERED_SUB = "orderedSub";
  public static final String TYPE = "type";
  public static final String STATUS = "status";
  public static final String PAYLOAD = "payload";
  public static final String CREATED_AT = "createdAt";
  public static final String UPDATED_AT = "updatedAt";
  public static final String LAST_ERROR = "lastError";

  // semantic values
  public static final String TYPE_INVENTORY_RELEASE = "INVENTORY_RELEASE";

  public static final String STATUS_PENDING = "PENDING";
  public static final String STATUS_PUBLISHED = "PUBLISHED";
  public static final String STATUS_PROCESSING = "PROCESSING";
  public static final String STATUS_DONE = "DONE";
  public static final String STATUS_FAILED = "FAILED";

  public static String cancelOutboxId(String orderId, String idempotencyKey) {
    return "ORDER_CANCELLED#" + orderId + "#" + idempotencyKey;
  }
}
