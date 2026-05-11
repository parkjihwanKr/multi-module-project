package com.memecommerce.payment.infra.constants;

public final class PaymentDdbConstants {
  private PaymentDdbConstants() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_TARGET_TYPE = "targetType";
  public static final String FIELD_TARGET_ID = "targetId";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_PROVIDER_STATUS = "providerStatus";
  public static final String FIELD_REFUND_STATUS = "refundStatus";
  public static final String FIELD_PRODUCT_ID = "productId";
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

  public static final String NAME_ID = "#id";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_REFUND_STATUS = "#refundStatus";
  public static final String NAME_PROVIDER_STATUS = "#providerStatus";
  public static final String NAME_AMOUNT = "#amount";
  public static final String NAME_VER = "#ver";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_PAYMENT_KEY_ID = "#paymentKeyId";
  public static final String NAME_REFUND_REQUESTED_AT = "#refundRequestedAt";
  public static final String NAME_REFUND_COMPLETED_AT = "#refundCompletedAt";
  public static final String NAME_REFUND_REASON = "#refundReason";
  public static final String NAME_PAYMENT_INTENT_ID = "#paymentIntentId";

  public static final String VALUE_PENDING_STATUS = ":pending";
  public static final String VALUE_NEXT_STATUS = ":next";
  public static final String VALUE_DONE_STATUS = ":done";
  public static final String VALUE_REFUNDED_STATUS = ":refunded";
  public static final String VALUE_SUCCEEDED_STATUS = ":succeeded";
  public static final String VALUE_PAYMENT_REFUNDING_STATUS = ":paymentRefunding";
  public static final String VALUE_REFUNDING_STATUS = ":refunding";
  public static final String VALUE_REFUND_SUCCEEDED_STATUS = ":refundSucceeded";
  public static final String VALUE_REFUND_NONE_STATUS = ":none";
  public static final String VALUE_CANCEL_STATUS = ":cancelStatus";
  public static final String VALUE_CANCEL_AMOUNT = ":cancelAmount";
  public static final String VALUE_IDEMPOTENCY_KEY = ":idempotencyKey";
  public static final String VALUE_EXPECTED_VER = ":expectedVer";
  public static final String VALUE_PAYMENT_INTENT_ID = ":paymentIntentId";
  public static final String VALUE_REFUND_COMPLETED_AT = ":refundCompletedAt";
  public static final String VALUE_REFUND_REASON = ":refundReason";
  public static final String VALUE_VER_INCREMENT = ":inc";
  public static final String VALUE_NOW = ":now";

  public static final String CONDITION_MARK_REFUNDING =
      "attribute_exists("
          + NAME_ID
          + ") AND "
          + NAME_STATUS
          + " = "
          + VALUE_SUCCEEDED_STATUS
          + " AND (attribute_not_exists("
          + NAME_REFUND_STATUS
          + ") OR "
          + NAME_REFUND_STATUS
          + " = "
          + VALUE_REFUND_NONE_STATUS
          + ") AND "
          + NAME_VER
          + " = "
          + VALUE_EXPECTED_VER;

  public static final String CONDITION_ID_NOT_EXISTS =
      "attribute_not_exists(" + NAME_ID + ")";

  public static final String CONDITION_CONFIRM_SYNC =
      "attribute_not_exists("
          + NAME_ID
          + ") OR ("
          + NAME_STATUS
          + " = "
          + VALUE_PENDING_STATUS
          + " AND "
          + NAME_PAYMENT_KEY_ID
          + " = "
          + VALUE_PAYMENT_INTENT_ID
          + ")";

  public static final String CONDITION_PENDING_PAYMENT_EXISTS =
      "attribute_exists("
          + NAME_ID
          + ") AND "
          + NAME_STATUS
          + " = "
          + VALUE_PENDING_STATUS;

  public static final String UPDATE_PAYMENT_SUCCEEDED =
      "SET "
          + NAME_STATUS
          + " = "
          + VALUE_NEXT_STATUS
          + ", "
          + NAME_UPDATED_AT
          + " = "
          + VALUE_NOW
          + " ADD "
          + NAME_VER
          + " "
          + VALUE_VER_INCREMENT;

  public static final String CONDITION_REFUND =
      "attribute_exists("
          + NAME_ID
          + ") AND "
          + NAME_STATUS
          + " = "
          + VALUE_PAYMENT_REFUNDING_STATUS
          + " AND "
          + NAME_AMOUNT
          + " = "
          + VALUE_CANCEL_AMOUNT
          + " AND "
          + NAME_PAYMENT_INTENT_ID
          + " = "
          + VALUE_IDEMPOTENCY_KEY
          + " AND "
          + NAME_REFUND_STATUS
          + " = "
          + VALUE_REFUNDING_STATUS
          + " AND "
          + NAME_VER
          + " = "
          + VALUE_EXPECTED_VER
          + " AND attribute_not_exists("
          + NAME_REFUND_COMPLETED_AT
          + ")";

  public static final String UPDATE_REFUND =
      "SET "
          + NAME_STATUS
          + " = "
          + VALUE_REFUNDED_STATUS
          + ", "
          + NAME_UPDATED_AT
          + " = "
          + VALUE_NOW
          + ", "
          + NAME_PROVIDER_STATUS
          + " = "
          + VALUE_CANCEL_STATUS
          + ", "
          + NAME_REFUND_COMPLETED_AT
          + " = "
          + VALUE_REFUND_COMPLETED_AT
          + ", "
          + NAME_REFUND_REASON
          + " = "
          + VALUE_REFUND_REASON
          + ", "
          + NAME_REFUND_STATUS
          + " = "
          + VALUE_REFUND_SUCCEEDED_STATUS
          + " ADD "
          + NAME_VER
          + " "
          + VALUE_VER_INCREMENT;

  public static final String UPDATE_MARK_REFUNDING =
      "SET "
          + NAME_STATUS
          + " = "
          + VALUE_PAYMENT_REFUNDING_STATUS
          + ", "
          + NAME_REFUND_STATUS
          + " = "
          + VALUE_REFUNDING_STATUS
          + ", "
          + NAME_PAYMENT_INTENT_ID
          + " = "
          + VALUE_PAYMENT_INTENT_ID
          + ", "
          + NAME_UPDATED_AT
          + " = "
          + VALUE_NOW
          + ", "
          + NAME_REFUND_REQUESTED_AT
          + " = "
          + VALUE_NOW
          + ", "
          + NAME_VER
          + " = "
          + NAME_VER
          + " + "
          + VALUE_VER_INCREMENT;
}
