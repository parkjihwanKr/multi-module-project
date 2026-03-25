package com.memecommerce.payment.infra.constants;

public final class PaymentConstants {

  private PaymentConstants() {}

  // PK
  public static final String ID = "id";
  public static final String IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String STATUS = "status";
  public static final String PROVIDER_STATUS = "providerStatus";
  public static final String REFUND_STATUS = "refundStatus";

  public static final String PRODUCT_ID = "productId";
  public static final String PRODUCT_QTY = "productQty";

  public static final String AMOUNT = "amount";
  public static final String CURRENCY = "currency";

  public static final String PROVIDER = "provider";
  public static final String PAYMENT_METHOD = "paymentMethod";
  public static final String PAYMENT_KEY_ID = "paymentKeyId";
  public static final String PAYMENT_INTENT_ID = "paymentIntentId";
  public static final String RECEIPT_URL = "receiptUrl";

  public static final String CREATED_AT = "createdAt";
  public static final String UPDATED_AT = "updatedAt";
  public static final String APPROVED_AT = "approvedAt";

  public static final String REFUND_REASON = "refundReason";
  public static final String REFUND_REQUESTED_AT = "refundRequestedAt";
  public static final String REFUND_PROCESSED_AT = "refundProcessedAt";
  public static final String REFUND_COMPLETED_AT = "refundCompletedAt";
  // public static final String CANCELED_AT = "cancelledAt";
  public static final String VER = "ver";
}
