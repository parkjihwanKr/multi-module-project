package com.memecommerce.payment.infra.constants;

public final class PaymentOutboxConstants {

  private PaymentOutboxConstants() {}

  public static final String ID = "id";

  public static final String EVENT_TYPE = "eventType";
  public static final String STATUS = "status";

  public static final String ORDER_ID = "orderId";
  @Deprecated
  public static final String PAYMENT_ID = "paymentId";

  public static final String CREATED_AT = "createdAt";
  public static final String UPDATED_AT = "updatedAt";
}
