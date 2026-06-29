package com.memecommerce.payment.infra.export.constants;

import com.memecommerce.payment.infra.constants.PaymentOutboundDdbTokens;

public class PaymentOutboundDdbExpressions {
  public static final String UPDATE_MARK_REFUNDING =
      "SET "
          + PaymentOutboundDdbTokens.NAME_STATUS
          + " = "
          + PaymentOutboundDdbTokens.VALUE_PAYMENT_REFUNDING_STATUS
          + ", "
          + PaymentOutboundDdbTokens.NAME_REFUND_STATUS
          + " = "
          + PaymentOutboundDdbTokens.VALUE_REFUNDING_STATUS
          + ", "
          + PaymentOutboundDdbTokens.NAME_PAYMENT_INTENT_ID
          + " = "
          + PaymentOutboundDdbTokens.VALUE_PAYMENT_INTENT_ID
          + ", "
          + PaymentOutboundDdbTokens.NAME_REFUND_REASON
          + " = "
          + PaymentOutboundDdbTokens.VALUE_REFUND_REASON
          + ", "
          + PaymentOutboundDdbTokens.NAME_UPDATED_AT
          + " = "
          + PaymentOutboundDdbTokens.VALUE_NOW
          + ", "
          + PaymentOutboundDdbTokens.NAME_REFUND_REQUESTED_AT
          + " = "
          + PaymentOutboundDdbTokens.VALUE_NOW
          + ", "
          + PaymentOutboundDdbTokens.NAME_VER
          + " = "
          + PaymentOutboundDdbTokens.NAME_VER
          + " + "
          + PaymentOutboundDdbTokens.VALUE_VER_INCREMENT;

  public static final String CONDITION_MARK_REFUNDING =
      "attribute_exists("
          + PaymentOutboundDdbTokens.NAME_ID
          + ") AND "
          + PaymentOutboundDdbTokens.NAME_STATUS
          + " = "
          + PaymentOutboundDdbTokens.VALUE_SUCCEEDED_STATUS
          + " AND (attribute_not_exists("
          + PaymentOutboundDdbTokens.NAME_REFUND_STATUS
          + ") OR "
          + PaymentOutboundDdbTokens.NAME_REFUND_STATUS
          + " = "
          + PaymentOutboundDdbTokens.VALUE_REFUND_NONE_STATUS
          + ") AND "
          + PaymentOutboundDdbTokens.NAME_VER
          + " = "
          + PaymentOutboundDdbTokens.VALUE_EXPECTED_VER;
}
