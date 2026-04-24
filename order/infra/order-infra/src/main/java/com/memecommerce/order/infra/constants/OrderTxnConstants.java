package com.memecommerce.order.infra.constants;

public final class OrderTxnConstants {
  private OrderTxnConstants() {}

  // Order item attribute keys (DDB)
  public static final String ID = "id";
  public static final String STATUS = "status";
  public static final String PRODUCT_ID = "productId";
  public static final String ORDERED_SUB = "orderedSub";
  public static final String IDEM = "idempotencyKey";
  public static final String QTY = "quantity";
  public static final String CREATED_AT = "createdAt";
  public static final String UPDATED_AT = "updatedAt";

  public static final String RECIPIENT_NAME = "recipientName";
  public static final String RECIPIENT_PHONE = "recipientPhoneNumber";
  public static final String RECIPIENT_ADDRESS = "recipientAddress";
  public static final String SHIPPING_MEMO = "shippingMemo";

  public static final String IS_DELETED = "isDeleted";

  public static final String CANCELLED_AT = "cancelledAt";
  public static final String CANCEL_REASON = "cancelReason";
  public static final String CANCEL_REASON_CODE = "cancelReasonCode";

  public static final String PAYMENT_KEY = "paymentKey";
  public static final String PAYMENT_PROVIDER = "paymentProvider";
  public static final String PAYMENT_METHOD = "paymentMethod";
  public static final String AMOUNT = "amount";
  public static final String CURRENCY = "currency";
}
