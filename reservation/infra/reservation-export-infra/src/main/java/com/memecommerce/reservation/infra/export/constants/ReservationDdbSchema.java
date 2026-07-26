package com.memecommerce.reservation.infra.export.constants;

public final class ReservationDdbSchema {

  private ReservationDdbSchema() {
  }

  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_QUANTITY = "quantity";
  public static final String FIELD_STATUS = "status";

  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_EXPIRES_AT = "expiresAt";
  public static final String FIELD_RELEASED_AT = "releasedAt";

  public static final String FIELD_TTL = "ttl";
  public static final String FIELD_VER = "ver";

  public static final String FIELD_ORDERED_SUB = "orderedSub";
  public static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
}