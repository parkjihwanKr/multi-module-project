package com.memecommerce.payment.infra.ddb.schema;

public final class PaymentDdbSchema {
  private PaymentDdbSchema() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_ITEM_TARGET_TYPE = "itemTargetType";
  public static final String FIELD_TARGET_ID = "targetId";
  public static final String FIELD_SUB = "sub";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PROVIDER_STATUS = "providerStatus";
  public static final String FIELD_REFUND_STATUS = "refundStatus";
  public static final String FIELD_TARGET_ITEM_ID = "targetItemId";
  public static final String FIELD_PRODUCT_QTY = "productQty";
  public static final String FIELD_AMOUNT = "amount";
  public static final String FIELD_CURRENCY = "currency";
  public static final String FIELD_PROVIDER = "provider";
  public static final String FIELD_PAYMENT_METHOD = "paymentMethod";
  public static final String FIELD_PAYMENT_KEY_ID = "paymentKeyId";
  public static final String FIELD_PAYMENT_INTENT_ID = "paymentIntentId";
  public static final String FIELD_RECEIPT_URL = "receiptUrl";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_APPROVED_AT = "approvedAt";
  public static final String FIELD_REFUND_REASON = "refundReason";
  public static final String FIELD_REFUND_REQUESTED_AT = "refundRequestedAt";
  public static final String FIELD_REFUND_PROCESSED_AT = "refundProcessedAt";
  public static final String FIELD_REFUND_COMPLETED_AT = "refundCompletedAt";
  public static final String FIELD_VER = "ver";
}
