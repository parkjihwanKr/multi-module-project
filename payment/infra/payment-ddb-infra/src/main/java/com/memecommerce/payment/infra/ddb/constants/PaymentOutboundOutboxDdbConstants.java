package com.memecommerce.payment.infra.ddb.constants;

public final class PaymentOutboundOutboxDdbConstants {
  private PaymentOutboundOutboxDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_EVENT_TYPE = "eventType";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PAYMENT_ID = "paymentId";
  public static final String FIELD_TARGET_TYPE = "targetType";
  public static final String FIELD_TARGET_ID = "targetId";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_ORDERED_SUB = "orderedSub";
  public static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";

  public static final String NAME_ID = "#id";
  public static final String CONDITION_ID_NOT_EXISTS = "attribute_not_exists(" + NAME_ID + ")";

  public static final String EVENT_TYPE_PAYMENT_REFUND_REQUESTED = "PAYMENT_REFUND_REQUESTED";
  public static final String STATUS_PENDING = "PENDING";
}
