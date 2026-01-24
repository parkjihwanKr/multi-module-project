package com.memecommerce.order.infra.txn;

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

  public static final String PAYMENT_KEY = "paymentKey";
  public static final String PAYMENT_PROVIDER = "paymentProvider";
  public static final String PAYMENT_METHOD = "paymentMethod";

  public static final String RECIPIENT_NAME = "recipientName";
  public static final String RECIPIENT_PHONE = "recipientPhoneNumber";
  public static final String RECIPIENT_ADDRESS = "recipientAddress";
  public static final String SHIPPING_MEMO = "shippingMemo";

  public static final String OWNER_SUB = "productOwnerSub";
  public static final String OWNER_NICKNAME = "productOwnerNickname";

  public static final String IS_DELETED = "isDeleted";

  // Reservation table keys
  public static final String ORDER_ID = "orderId";
  public static final String EXPIRES_AT = "expiresAt";
}
