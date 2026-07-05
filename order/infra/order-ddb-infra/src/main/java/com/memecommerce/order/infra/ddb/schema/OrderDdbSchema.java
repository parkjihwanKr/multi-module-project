package com.memecommerce.order.infra.ddb.schema;

public final class OrderDdbSchema {

  private OrderDdbSchema() {
  }

  public static final String FIELD_ID = "id";
  public static final String FIELD_ORDER_TYPE = "orderType";
  public static final String FIELD_TARGET_ID = "targetId";
  public static final String FIELD_PRICE = "price";
  public static final String FIELD_TOTAL_PRICE = "totalPrice";
  public static final String FIELD_QUANTITY = "quantity";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_PAID_AT = "paidAt";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_ORDERED_SUB = "orderedSub";
  public static final String FIELD_ITEM_OWNER_SUB = "itemOwnerSub";
  public static final String FIELD_ITEM_OWNER_NICKNAME = "itemOwnerNickname";
  public static final String FIELD_ITEM_COVER_IMAGE_KEY = "itemCoverImageKey";
  public static final String FIELD_ITEM_NAME = "itemName";
  public static final String FIELD_ITEM_DESCRIPTION = "itemDescription";
  public static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String FIELD_PAYMENT_KEY = "paymentKey";
  public static final String FIELD_PAYMENT_PROVIDER = "paymentProvider";
  public static final String FIELD_PAYMENT_METHOD = "paymentMethod";
  public static final String FIELD_AMOUNT = "amount";
  public static final String FIELD_CURRENCY = "currency";
  public static final String FIELD_CANCELLED_AT = "cancelledAt";
  public static final String FIELD_CANCEL_REASON = "cancelReason";
  public static final String FIELD_CANCEL_REASON_CODE = "cancelReasonCode";
  public static final String FIELD_CANCEL_CODE = "cancelCode";
  public static final String FIELD_IS_DELETED = "isDeleted";
  public static final String FIELD_DELETED_AT = "deletedAt";
  public static final String FIELD_RECIPIENT_NAME = "recipientName";
  public static final String FIELD_RECIPIENT_PHONE_NUMBER = "recipientPhoneNumber";
  public static final String FIELD_RECIPIENT_ADDRESS = "recipientAddress";
  public static final String FIELD_SHIPPING_MEMO = "shippingMemo";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_AGGREGATION_DATE = "aggregationDate";
  public static final String FIELD_TOTAL_COUNT = "totalCount";
  public static final String FIELD_PREPARE_COUNT = "prepareCount";
  public static final String FIELD_PAYMENT_PENDING_COUNT = "paymentPendingCount";
  public static final String FIELD_PAID_COUNT = "paidCount";
  public static final String FIELD_SHIPPING_COUNT = "shippingCount";
  public static final String FIELD_COMPLETED_COUNT = "completedCount";
  public static final String FIELD_CONFIRMED_COUNT = "confirmedCount";
  public static final String FIELD_REJECTED_COUNT = "rejectedCount";
  public static final String FIELD_REFUNDING_COUNT = "refundingCount";
  public static final String FIELD_CANCELLED_COUNT = "cancelledCount";
  public static final String FIELD_REFUNDED_COUNT = "refundedCount";
  public static final String FIELD_DELETED_COUNT = "deletedCount";

  public static final String OUTBOX_FIELD_ID = "id";
  public static final String OUTBOX_FIELD_ORDER_ID = "orderId";
  public static final String OUTBOX_FIELD_ORDER_TYPE = "orderType";
  public static final String OUTBOX_FIELD_TARGET_TYPE = "targetType";
  public static final String OUTBOX_FIELD_TARGET_ID = "targetId";
  public static final String OUTBOX_FIELD_QTY = "qty";
  public static final String OUTBOX_FIELD_ORDERED_SUB = "orderedSub";
  public static final String OUTBOX_FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String OUTBOX_FIELD_REASON_CODE = "reasonCode";
  public static final String OUTBOX_FIELD_PAYMENT_ID = "paymentId";
  public static final String OUTBOX_FIELD_PAYMENT_KEY = "paymentKey";
  public static final String OUTBOX_FIELD_AMOUNT = "amount";
  public static final String OUTBOX_FIELD_CURRENCY = "currency";
  public static final String OUTBOX_FIELD_TYPE = "type";
  public static final String OUTBOX_FIELD_STATUS = "status";
  public static final String OUTBOX_FIELD_NEXT_STATUS = "nextStatus";
  public static final String OUTBOX_FIELD_PAYLOAD = "payload";
  public static final String OUTBOX_FIELD_RETRY_COUNT = "retryCount";
  public static final String OUTBOX_FIELD_CREATED_AT = "createdAt";
  public static final String OUTBOX_FIELD_UPDATED_AT = "updatedAt";
  public static final String OUTBOX_FIELD_LAST_ERROR = "lastError";

  public static final String OUTBOX_TYPE_INVENTORY_RELEASE = "INVENTORY_RELEASE";
  public static final String OUTBOX_TYPE_PAYMENT_PENDING = "ORDER_PAYMENT_PENDING";
  public static final String OUTBOX_TYPE_PAYMENT_CONFIRMED = "ORDER_PAYMENT_CONFIRMED";

  public static final String OUTBOX_STATUS_PENDING = "PENDING";
  public static final String OUTBOX_STATUS_PUBLISHED = "PUBLISHED";
  public static final String OUTBOX_STATUS_PROCESSING = "PROCESSING";
  public static final String OUTBOX_STATUS_DONE = "DONE";
  public static final String OUTBOX_STATUS_FAILED = "FAILED";

  public static final String CURSOR_DELIMITER = "|";
  public static final String OUTBOX_ID_DELIMITER = "#";

  public static final String CANCELLATION_CODE_CONDITIONAL_CHECK_FAILED =
      "ConditionalCheckFailed";
  public static final String EMPTY = "";
}
