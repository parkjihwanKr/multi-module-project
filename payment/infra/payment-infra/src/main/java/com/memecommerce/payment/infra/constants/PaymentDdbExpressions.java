package com.memecommerce.payment.infra.constants;

public final class PaymentDdbExpressions {
  private PaymentDdbExpressions() {}

  public static final String CONDITION_MARK_REFUNDING =
      "attribute_exists("
          + PaymentDdbTokens.NAME_ID
          + ") AND "
          + PaymentDdbTokens.NAME_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_SUCCEEDED_STATUS
          + " AND (attribute_not_exists("
          + PaymentDdbTokens.NAME_REFUND_STATUS
          + ") OR "
          + PaymentDdbTokens.NAME_REFUND_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_REFUND_NONE_STATUS
          + ") AND "
          + PaymentDdbTokens.NAME_VER
          + " = "
          + PaymentDdbTokens.VALUE_EXPECTED_VER;

  public static final String CONDITION_ID_NOT_EXISTS =
      "attribute_not_exists(" + PaymentDdbTokens.NAME_ID + ")";

  public static final String CONDITION_CONFIRM_SYNC =
      "attribute_not_exists("
          + PaymentDdbTokens.NAME_ID
          + ") OR ("
          + PaymentDdbTokens.NAME_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_PENDING_STATUS
          + " AND "
          + PaymentDdbTokens.NAME_PAYMENT_KEY_ID
          + " = "
          + PaymentDdbTokens.VALUE_PAYMENT_KEY_ID
          + " AND "
          + PaymentDdbTokens.NAME_PAYMENT_INTENT_ID
          + " = "
          + PaymentDdbTokens.VALUE_PAYMENT_INTENT_ID
          + ")";

  public static final String CONDITION_PENDING_PAYMENT_EXISTS =
      "attribute_exists("
          + PaymentDdbTokens.NAME_ID
          + ") AND "
          + "("
          + PaymentDdbTokens.NAME_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_PENDING_STATUS
          + " OR "
          + PaymentDdbTokens.NAME_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_SUCCEEDED_STATUS
          + ")";

  public static final String UPDATE_PAYMENT_SUCCEEDED =
      "SET "
          + PaymentDdbTokens.NAME_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_NEXT_STATUS
          + ", "
          + PaymentDdbTokens.NAME_UPDATED_AT
          + " = "
          + PaymentDdbTokens.VALUE_NOW
          + " ADD "
          + PaymentDdbTokens.NAME_VER
          + " "
          + PaymentDdbTokens.VALUE_VER_INCREMENT;

  public static final String CONDITION_REFUND =
      "attribute_exists("
          + PaymentDdbTokens.NAME_ID
          + ") AND "
          + PaymentDdbTokens.NAME_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_PAYMENT_REFUNDING_STATUS
          + " AND "
          + PaymentDdbTokens.NAME_AMOUNT
          + " = "
          + PaymentDdbTokens.VALUE_CANCEL_AMOUNT
          + " AND "
          + PaymentDdbTokens.NAME_PAYMENT_INTENT_ID
          + " = "
          + PaymentDdbTokens.VALUE_IDEMPOTENCY_KEY
          + " AND "
          + PaymentDdbTokens.NAME_REFUND_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_REFUNDING_STATUS
          + " AND "
          + PaymentDdbTokens.NAME_VER
          + " = "
          + PaymentDdbTokens.VALUE_EXPECTED_VER
          + " AND attribute_not_exists("
          + PaymentDdbTokens.NAME_REFUND_COMPLETED_AT
          + ")";

  public static final String UPDATE_REFUND =
      "SET "
          + PaymentDdbTokens.NAME_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_REFUNDED_STATUS
          + ", "
          + PaymentDdbTokens.NAME_UPDATED_AT
          + " = "
          + PaymentDdbTokens.VALUE_NOW
          + ", "
          + PaymentDdbTokens.NAME_PROVIDER_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_CANCEL_STATUS
          + ", "
          + PaymentDdbTokens.NAME_REFUND_COMPLETED_AT
          + " = "
          + PaymentDdbTokens.VALUE_REFUND_COMPLETED_AT
          + ", "
          + PaymentDdbTokens.NAME_REFUND_REASON
          + " = "
          + PaymentDdbTokens.VALUE_REFUND_REASON
          + ", "
          + PaymentDdbTokens.NAME_REFUND_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_REFUND_SUCCEEDED_STATUS
          + " ADD "
          + PaymentDdbTokens.NAME_VER
          + " "
          + PaymentDdbTokens.VALUE_VER_INCREMENT;

  public static final String UPDATE_MARK_REFUNDING =
      "SET "
          + PaymentDdbTokens.NAME_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_PAYMENT_REFUNDING_STATUS
          + ", "
          + PaymentDdbTokens.NAME_REFUND_STATUS
          + " = "
          + PaymentDdbTokens.VALUE_REFUNDING_STATUS
          + ", "
          + PaymentDdbTokens.NAME_PAYMENT_INTENT_ID
          + " = "
          + PaymentDdbTokens.VALUE_PAYMENT_INTENT_ID
          + ", "
          + PaymentDdbTokens.NAME_UPDATED_AT
          + " = "
          + PaymentDdbTokens.VALUE_NOW
          + ", "
          + PaymentDdbTokens.NAME_REFUND_REQUESTED_AT
          + " = "
          + PaymentDdbTokens.VALUE_NOW
          + ", "
          + PaymentDdbTokens.NAME_VER
          + " = "
          + PaymentDdbTokens.NAME_VER
          + " + "
          + PaymentDdbTokens.VALUE_VER_INCREMENT;
}
