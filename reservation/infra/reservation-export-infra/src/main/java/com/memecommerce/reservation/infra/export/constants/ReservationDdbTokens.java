package com.memecommerce.reservation.infra.export.constants;

public final class ReservationDdbTokens {

  private ReservationDdbTokens() {
  }

  public static final String NAME_ORDER_ID = "#orderId";
  public static final String NAME_PRODUCT_ID = "#productId";
  public static final String NAME_QUANTITY = "#quantity";
  public static final String NAME_STATUS = "#status";

  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_EXPIRES_AT = "#expiresAt";
  public static final String NAME_RELEASED_AT = "#releasedAt";

  public static final String NAME_TTL = "#ttl";
  public static final String NAME_VER = "#ver";

  public static final String NAME_ORDERED_SUB = "#orderedSub";
  public static final String NAME_IDEMPOTENCY_KEY = "#idempotencyKey";
}