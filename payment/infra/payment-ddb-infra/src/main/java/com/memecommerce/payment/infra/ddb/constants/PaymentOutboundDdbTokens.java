package com.memecommerce.payment.infra.ddb.constants;

public final class PaymentOutboundDdbTokens {
  private PaymentOutboundDdbTokens() {}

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
  public static final String VALUE_PAYMENT_KEY_ID = ":paymentKeyId";
  public static final String VALUE_PAYMENT_INTENT_ID = ":paymentIntentId";
  public static final String VALUE_REFUND_COMPLETED_AT = ":refundCompletedAt";
  public static final String VALUE_REFUND_REASON = ":refundReason";
  public static final String VALUE_VER_INCREMENT = ":inc";
  public static final String VALUE_NOW = ":now";
}
