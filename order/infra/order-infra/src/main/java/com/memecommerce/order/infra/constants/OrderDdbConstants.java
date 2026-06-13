package com.memecommerce.order.infra.constants;

public final class OrderDdbConstants {
  private OrderDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_ORDER_TYPE = "orderType";
  public static final String FIELD_PRODUCT_ID = "productId";
  public static final String FIELD_PRICE = "price";
  public static final String FIELD_TOTAL_PRICE = "totalPrice";
  public static final String FIELD_QUANTITY = "quantity";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_PAID_AT = "paidAt";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_ORDERED_SUB = "orderedSub";
  public static final String FIELD_PRODUCT_OWNER_SUB = "productOwnerSub";
  public static final String FIELD_PRODUCT_OWNER_NICKNAME = "productOwnerNickname";
  public static final String FIELD_PRODUCT_COVER_IMAGE_KEY = "productCoverImageKey";
  public static final String FIELD_PRODUCT_NAME = "productName";
  public static final String FIELD_PRODUCT_DESCRIPTION = "productDescription";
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
  public static final String OUTBOX_FIELD_ID = "id";
  public static final String OUTBOX_FIELD_ORDER_ID = "orderId";
  public static final String OUTBOX_FIELD_ORDER_TYPE = "orderType";
  public static final String OUTBOX_FIELD_PRODUCT_ID = "productId";
  public static final String OUTBOX_FIELD_QTY = "qty";
  public static final String OUTBOX_FIELD_ORDERED_SUB = "orderedSub";
  public static final String OUTBOX_FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  public static final String OUTBOX_FIELD_PAYMENT_ID = "paymentId";
  public static final String OUTBOX_FIELD_PAYMENT_KEY = "paymentKey";
  public static final String OUTBOX_FIELD_AMOUNT = "amount";
  public static final String OUTBOX_FIELD_CURRENCY = "currency";
  public static final String OUTBOX_FIELD_TYPE = "type";
  public static final String OUTBOX_FIELD_STATUS = "status";
  public static final String OUTBOX_FIELD_PAYLOAD = "payload";
  public static final String OUTBOX_FIELD_RETRY_COUNT = "retryCount";
  public static final String OUTBOX_FIELD_CREATED_AT = "createdAt";
  public static final String OUTBOX_FIELD_UPDATED_AT = "updatedAt";
  public static final String OUTBOX_FIELD_LAST_ERROR = "lastError";

  public static final String OUTBOX_TYPE_INVENTORY_RELEASE = "INVENTORY_RELEASE";
  public static final String OUTBOX_TYPE_PAYMENT_CONFIRMED = "TYPE_STATUS_REQUESTED";
  public static final String OUTBOX_STATUS_PENDING = "PENDING";
  public static final String OUTBOX_STATUS_PUBLISHED = "PUBLISHED";
  public static final String OUTBOX_STATUS_PROCESSING = "PROCESSING";
  public static final String OUTBOX_STATUS_DONE = "DONE";
  public static final String OUTBOX_STATUS_FAILED = "FAILED";
  public static final String CURSOR_DELIMITER = "|";
  public static final String OUTBOX_ID_DELIMITER = "#";

  public static final String NAME_PK = "#pk";
  public static final String NAME_ID = "#id";
  public static final String NAME_ORDER_TYPE = "#orderType";
  public static final String NAME_ST = "#st";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_ORDERED_SUB = "#orderedSub";
  public static final String NAME_SUB = "#sub";
  public static final String NAME_IDEMPOTENCY_KEY = "#idem";
  public static final String NAME_PRODUCT_ID = "#productId";
  public static final String NAME_QUANTITY = "#qty";
  public static final String NAME_PAYMENT_KEY = "#paymentKey";
  public static final String NAME_PAYMENT_PROVIDER = "#paymentProvider";
  public static final String NAME_PAYMENT_METHOD = "#paymentMethod";
  public static final String NAME_AMOUNT = "#amount";
  public static final String NAME_CURRENCY = "#currency";
  public static final String NAME_RECIPIENT_NAME = "#rn";
  public static final String NAME_RECIPIENT_PHONE = "#rp";
  public static final String NAME_RECIPIENT_ADDRESS = "#ra";
  public static final String NAME_SHIPPING_MEMO = "#sm";
  public static final String NAME_CANCELLED_AT = "#cancelledAt";
  public static final String NAME_CANCEL_REASON = "#cancelReason";
  public static final String NAME_CANCEL_REASON_CODE = "#cancelReasonCode";
  public static final String NAME_CANCEL_CODE = "#cancelCode";
  public static final String NAME_DELETED_AT = "#deletedAt";
  public static final String NAME_IS_DELETED = "#isDeleted";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";
  public static final String NAME_LAST_ERROR = "#lastError";
  public static final String NAME_PAID_AT = "#paidAt";
  public static final String NAME_FIELD_PREFIX = "#field";
  public static final String PROJECTION_STATUS_SUB_IDEMPOTENCY_KEY =
      NAME_ST + ", " + NAME_SUB + ", " + NAME_IDEMPOTENCY_KEY;
  public static final String PROJECTION_STATUS_IDEMPOTENCY_KEY =
      NAME_ST + ", " + NAME_IDEMPOTENCY_KEY;
  public static final String PROJECTION_STATUS = NAME_ST;
  public static final String CANCELLATION_CODE_CONDITIONAL_CHECK_FAILED =
      "ConditionalCheckFailed";
  public static final String EMPTY = "";

  public static final String VALUE_PREPARE = ":prepare";
  public static final String VALUE_PAYMENT_PENDING = ":paymentPending";
  public static final String VALUE_CANCELLED = ":cancelled";
  public static final String VALUE_COMPLETED = ":completed";
  public static final String VALUE_REFUNDED = ":refunded";
  public static final String VALUE_REJECTED = ":rejected";
  public static final String VALUE_PAID = ":paid";
  public static final String VALUE_PAID_AT = ":paidAt";
  public static final String VALUE_NOW = ":now";
  public static final String VALUE_SUB = ":sub";
  public static final String VALUE_IDEMPOTENCY_KEY = ":idem";
  public static final String VALUE_PRODUCT_ID = ":productId";
  public static final String VALUE_ORDER_TYPE = ":orderType";
  public static final String VALUE_QUANTITY = ":qty";
  public static final String VALUE_PAYMENT_KEY = ":paymentKey";
  public static final String VALUE_PAYMENT_PROVIDER = ":paymentProvider";
  public static final String VALUE_PAYMENT_METHOD = ":paymentMethod";
  public static final String VALUE_AMOUNT = ":amount";
  public static final String VALUE_CURRENCY = ":currency";
  public static final String VALUE_RECIPIENT_NAME = ":rn";
  public static final String VALUE_RECIPIENT_PHONE = ":rp";
  public static final String VALUE_RECIPIENT_ADDRESS = ":ra";
  public static final String VALUE_SHIPPING_MEMO = ":sm";
  public static final String VALUE_CANCEL = ":cancel";
  public static final String VALUE_REASON = ":reason";
  public static final String VALUE_REASON_CODE = ":reasonCode";
  public static final String VALUE_PENDING = ":pending";
  public static final String VALUE_PUBLISHED = ":published";
  public static final String VALUE_PROCESSING = ":proc";
  public static final String VALUE_DONE = ":done";
  public static final String VALUE_FAILED = ":failed";
  public static final String VALUE_ERROR = ":err";
  public static final String VALUE_REFUNDING = ":refunding";
  public static final String VALUE_SHIPPING = ":shipping";
  public static final String VALUE_CANCEL_CODE = ":cancelCode";
  public static final String VALUE_FALSE = ":false";
  public static final String VALUE_ORDERED_SUB = ":orderedSub";
  public static final String VALUE_PRODUCT_OWNER_SUB = ":productOwnerSub";
  public static final String VALUE_VALUE_PREFIX = ":value";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_DELETED_AT = ":deletedAt";
  public static final String VALUE_FLAG = ":flag";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_EXPECTED_FLAG = ":expectedFlag";
  public static final String VALUE_EXPECTED_VER = ":expectedVer";
  public static final String VALUE_INITIAL_VER = ":initialVer";
  public static final String VALUE_VER_INCREMENT = ":verIncrement";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_PK =
      "attribute_not_exists(" + NAME_PK + ")";
  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME =
      "attribute_not_exists(" + NAME_ID + ")";
  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID_FIELD =
      "attribute_not_exists(" + FIELD_ID + ")";
  public static final String CONDITION_ATTRIBUTE_EXISTS_ID_NAME =
      "attribute_exists(" + NAME_ID + ")";
  public static final String CONDITION_ATTRIBUTE_EXISTS_ID =
      "attribute_exists(" + FIELD_ID + ")";
  public static final String CONDITION_UPDATE_ON_CREATE_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME + " AND " + NAME_STATUS + " = " + VALUE_PREPARE;
  public static final String CONDITION_MARK_PAID_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME
          + " AND (" + NAME_STATUS + " = " + VALUE_PREPARE
          + " OR " + NAME_STATUS + " = " + VALUE_CANCELLED + ")";
  public static final String CONDITION_STATUS_PREPARE_OR_CANCELLED =
      NAME_STATUS + " IN (" + VALUE_PREPARE + ", " + VALUE_CANCELLED + ")";
  public static final String CONDITION_MARK_DELETED_ALLOWED =
      NAME_STATUS + " IN (" + VALUE_COMPLETED + ", " + VALUE_REFUNDED + ", "
          + VALUE_REJECTED + ")";
  public static final String CONDITION_MARK_PAID_IF_AWAITING_PAYMENT =
      CONDITION_ATTRIBUTE_EXISTS_ID + " AND (" + NAME_STATUS + " = " + VALUE_PREPARE
          + " OR " + NAME_STATUS + " = " + VALUE_PAYMENT_PENDING + ")";
  public static final String CONDITION_FILTER_NOT_DELETED =
      "attribute_not_exists(" + NAME_IS_DELETED + ") OR " + NAME_IS_DELETED + " = "
          + VALUE_FALSE;
  public static final String CONDITION_FILTER_STATUS_AND_NOT_DELETED =
      NAME_STATUS + " = " + VALUE_STATUS + " AND (" + CONDITION_FILTER_NOT_DELETED + ")";
  public static final String KEY_CONDITION_ORDERED_SUB_PRODUCT_ID =
      FIELD_ORDERED_SUB + " = " + VALUE_ORDERED_SUB + " AND " + FIELD_PRODUCT_ID + " = "
          + VALUE_PRODUCT_ID;
  public static final String KEY_CONDITION_IDEMPOTENCY_KEY =
      FIELD_IDEMPOTENCY_KEY + " = " + VALUE_IDEMPOTENCY_KEY;
  public static final String KEY_CONDITION_ORDERED_SUB =
      FIELD_ORDERED_SUB + " = " + VALUE_ORDERED_SUB;
  public static final String KEY_CONDITION_PRODUCT_OWNER_SUB =
      FIELD_PRODUCT_OWNER_SUB + " = " + VALUE_PRODUCT_OWNER_SUB;
  public static final String CONDITION_PREPARE_REUSE_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME
          + " AND " + NAME_ST + "=" + VALUE_PAYMENT_PENDING
          + " AND " + NAME_IDEMPOTENCY_KEY + "=" + VALUE_IDEMPOTENCY_KEY;
  public static final String CONDITION_PATCH_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME
          + " AND " + NAME_ORDERED_SUB + "=" + VALUE_SUB
          + " AND " + NAME_IDEMPOTENCY_KEY + "=" + VALUE_IDEMPOTENCY_KEY
          + " AND " + NAME_PRODUCT_ID + "=" + VALUE_PRODUCT_ID
          + " AND (" + NAME_ST + "=" + VALUE_PAYMENT_PENDING
          + " OR " + NAME_ST + "=" + VALUE_PREPARE + ")";
  public static final String CONDITION_PREPARE_OVERWRITE_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME + " AND " + NAME_ST + " = " + VALUE_PAYMENT_PENDING;
  public static final String CONDITION_CANCEL_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME
          + " AND " + NAME_ORDERED_SUB + " = " + VALUE_SUB + " AND ("
          + "(" + NAME_ST + " = " + VALUE_PAYMENT_PENDING + " AND "
          + NAME_IDEMPOTENCY_KEY + " = " + VALUE_IDEMPOTENCY_KEY + ") OR "
          + "(" + NAME_ST + " = " + VALUE_CANCELLED + " AND "
          + NAME_IDEMPOTENCY_KEY + " = " + VALUE_IDEMPOTENCY_KEY + ")"
          + ")";
  public static final String CONDITION_OUTBOX_PENDING =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME + " AND " + NAME_ST + "=" + VALUE_PENDING;
  public static final String CONDITION_OUTBOX_DONE_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME
          + " AND (" + NAME_ST + "=" + VALUE_PROCESSING + " OR " + NAME_ST + "="
          + VALUE_PENDING + " OR " + NAME_ST + "=" + VALUE_PUBLISHED + ")";
  public static final String CONDITION_OUTBOX_DONE_FROM_PROCESSING_OR_PENDING =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME + " AND (" + NAME_ST + "=" + VALUE_PROCESSING
          + " OR " + NAME_ST + "=" + VALUE_PENDING + ")";
  public static final String CONDITION_OUTBOX_RETRY_PROCESSING_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME
          + " AND (" + NAME_ST + "=" + VALUE_PUBLISHED + " OR " + NAME_ST + "="
          + VALUE_PENDING + " OR " + NAME_ST + "=" + VALUE_FAILED + ")";
  public static final String CONDITION_REFUND_SYNC_ORDER_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME + " AND (" + NAME_STATUS + " = " + VALUE_SHIPPING
          + " OR " + NAME_STATUS + " = " + VALUE_PAID + ")";
  public static final String CONDITION_REFUND_MARK_DONE_ORDER_ALLOWED =
      CONDITION_ATTRIBUTE_EXISTS_ID_NAME + " AND (" + NAME_ST + "=" + VALUE_REFUNDING
          + ") AND (" + NAME_IDEMPOTENCY_KEY + " = " + VALUE_IDEMPOTENCY_KEY + ")";
  public static final String CONDITION_SOFT_DELETE_ALLOWED =
      "attribute_exists(" + FIELD_ID + ") AND (attribute_not_exists(" + NAME_IS_DELETED + ") OR "
          + NAME_IS_DELETED + " = " + VALUE_EXPECTED_FLAG + ")";
  public static final String CONDITION_RESTORE_ALLOWED =
      "attribute_exists(" + FIELD_ID + ") AND " + NAME_IS_DELETED + " = " + VALUE_EXPECTED_FLAG;
  public static final String CONDITION_VERSION_MATCH =
      NAME_VER + " = " + VALUE_EXPECTED_VER;
  public static final String CONDITION_VERSION_MATCH_IF_PRESENT =
      "(attribute_not_exists(" + NAME_VER + ") OR " + NAME_VER + " = " + VALUE_EXPECTED_VER + ")";

  public static final String UPDATE_SET_STATUS =
      "SET " + NAME_STATUS + " = " + VALUE_STATUS;
  public static final String UPDATE_SET_PREFIX = "SET ";
  public static final String UPDATE_VER_INCREMENT =
      NAME_VER + " = if_not_exists(" + NAME_VER + ", " + VALUE_INITIAL_VER + ") + "
          + VALUE_VER_INCREMENT;
  public static final String UPDATE_SET_MARK_PAID_IF_AWAITING_PAYMENT =
      "SET " + NAME_STATUS + " = " + VALUE_PAID
          + ", " + NAME_PAID_AT + " = " + VALUE_PAID_AT
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + UPDATE_VER_INCREMENT;
  public static final String UPDATE_SET_PREPARE_REUSE =
      "SET " + NAME_RECIPIENT_NAME + "=" + VALUE_RECIPIENT_NAME
          + ", " + NAME_RECIPIENT_PHONE + "=" + VALUE_RECIPIENT_PHONE
          + ", " + NAME_RECIPIENT_ADDRESS + "=" + VALUE_RECIPIENT_ADDRESS
          + ", " + NAME_SHIPPING_MEMO + "=" + VALUE_SHIPPING_MEMO
          + ", " + NAME_UPDATED_AT + "=" + VALUE_NOW
          + ", " + UPDATE_VER_INCREMENT;
  public static final String UPDATE_SET_PATCH_PAYMENT =
      "SET " + NAME_QUANTITY + "=" + VALUE_QUANTITY
          + ", " + NAME_PAYMENT_KEY + "=" + VALUE_PAYMENT_KEY
          + ", " + NAME_PAYMENT_PROVIDER + "=" + VALUE_PAYMENT_PROVIDER
          + ", " + NAME_PAYMENT_METHOD + "=" + VALUE_PAYMENT_METHOD
          + ", " + NAME_AMOUNT + "=" + VALUE_AMOUNT
          + ", " + NAME_CURRENCY + "=" + VALUE_CURRENCY
          + ", " + NAME_UPDATED_AT + "=" + VALUE_NOW
          + ", " + UPDATE_VER_INCREMENT;
  public static final String UPDATE_SET_PREPARE_OVERWRITE_CANCEL =
      "SET " + NAME_ST + " = " + VALUE_CANCEL + ", " + NAME_UPDATED_AT + " = " + VALUE_NOW
          + ", " + UPDATE_VER_INCREMENT;
  public static final String UPDATE_SET_CANCEL =
      "SET " + NAME_ST + " = " + VALUE_CANCELLED
          + ", " + NAME_CANCEL_REASON + " = " + VALUE_REASON
          + ", " + NAME_CANCEL_REASON_CODE + " = " + VALUE_REASON_CODE
          + ", " + NAME_CANCELLED_AT + " = " + VALUE_NOW
          + ", " + NAME_UPDATED_AT + " = " + VALUE_NOW
          + ", " + UPDATE_VER_INCREMENT;
  public static final String UPDATE_SET_OUTBOX_PUBLISHED =
      "SET " + NAME_ST + "=" + VALUE_PUBLISHED + ", " + NAME_UPDATED_AT + "=" + VALUE_NOW;
  public static final String UPDATE_SET_OUTBOX_PROCESSING =
      "SET " + NAME_ST + "=" + VALUE_PROCESSING + ", " + NAME_UPDATED_AT + "=" + VALUE_NOW;
  public static final String UPDATE_SET_OUTBOX_DONE =
      "SET " + NAME_ST + "=" + VALUE_DONE + ", " + NAME_UPDATED_AT + "=" + VALUE_NOW;
  public static final String UPDATE_SET_OUTBOX_FAILED =
      "SET " + NAME_ST + "=" + VALUE_FAILED
          + ", " + NAME_LAST_ERROR + "=" + VALUE_ERROR
          + ", " + NAME_UPDATED_AT + "=" + VALUE_NOW;
  public static final String UPDATE_SET_REFUND_DONE =
      "SET " + NAME_ST + "=" + VALUE_REFUNDED + ", " + NAME_UPDATED_AT + "=" + VALUE_NOW
          + ", " + UPDATE_VER_INCREMENT;
  public static final String UPDATE_SET_REFUND_SYNC =
      "SET " + NAME_STATUS + " = " + VALUE_REFUNDING
          + ", " + NAME_CANCEL_CODE + " = " + VALUE_CANCEL_CODE
          + ", " + NAME_CANCELLED_AT + " = " + VALUE_NOW
          + ", " + NAME_UPDATED_AT + " = " + VALUE_NOW
          + ", " + NAME_IDEMPOTENCY_KEY + " = " + VALUE_IDEMPOTENCY_KEY
          + ", " + UPDATE_VER_INCREMENT;
  public static final String UPDATE_SET_SOFT_DELETE_FIELDS =
      "SET "
          + NAME_DELETED_AT + " = " + VALUE_DELETED_AT
          + ", " + NAME_IS_DELETED + " = " + VALUE_FLAG
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + NAME_VER + " = " + NAME_VER + " + " + VALUE_VER_INCREMENT;
  public static final String UPDATE_RESTORE_FIELDS =
      "REMOVE " + NAME_DELETED_AT
          + " SET " + NAME_IS_DELETED + " = " + VALUE_FLAG
          + ", " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT
          + ", " + NAME_VER + " = " + NAME_VER + " + " + VALUE_VER_INCREMENT;

}
