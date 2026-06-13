package com.memecommerce.payment.infra.mapper;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.infra.constants.PaymentDdbExpressions;
import com.memecommerce.payment.infra.constants.PaymentDdbSchema;
import com.memecommerce.payment.infra.constants.PaymentDdbTokens;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PaymentRecordMapper {
  private PaymentRecordMapper() {}

  public static Map<String, AttributeValue> toItem(Payment payment) {
    Map<String, AttributeValue> item = new HashMap<>();

    putString(item, PaymentDdbSchema.FIELD_ID, payment.getId());
    putString(
        item,
        PaymentDdbSchema.FIELD_TARGET_TYPE,
        payment.getTargetType() == null ? null : payment.getTargetType().getCode());
    putString(item, PaymentDdbSchema.FIELD_TARGET_ID, payment.getTargetId());
    putString(
        item,
        PaymentDdbSchema.FIELD_STATUS,
        payment.getStatus() == null ? null : payment.getStatus().getCode());
    putInstantEpochMillis(item, PaymentDdbSchema.FIELD_CREATED_AT, payment.getCreatedAt());
    putInstantEpochMillis(item, PaymentDdbSchema.FIELD_UPDATED_AT, payment.getUpdatedAt());
    putLong(item, PaymentDdbSchema.FIELD_VER, defaultVer(payment.getVer()));

    putString(item, PaymentDdbSchema.FIELD_ITEM_TARGET_ID, payment.getItemTargetId());
    putLong(item, PaymentDdbSchema.FIELD_PRODUCT_QTY, payment.getproductQty());

    putDecimal(item, PaymentDdbSchema.FIELD_AMOUNT, payment.getAmount());
    putString(item, PaymentDdbSchema.FIELD_CURRENCY, payment.getCurrency());

    putString(
        item,
        PaymentDdbSchema.FIELD_PROVIDER,
        payment.getProvider() == null ? null : payment.getProvider().getCode());
    putString(item, PaymentDdbSchema.FIELD_PAYMENT_METHOD, payment.getPaymentMethod());
    putString(item, PaymentDdbSchema.FIELD_PAYMENT_INTENT_ID, payment.getPaymentIntentId());
    putString(item, PaymentDdbSchema.FIELD_RECEIPT_URL, payment.getReceiptUrl());
    putString(item, PaymentDdbSchema.FIELD_PAYMENT_KEY_ID, payment.getPaymentKeyId());
    putString(item, PaymentDdbSchema.FIELD_PROVIDER_STATUS, payment.getProviderStatusCode());
    putInstantEpochMillis(item, PaymentDdbSchema.FIELD_APPROVED_AT, payment.getApprovedAt());

    putString(
        item,
        PaymentDdbSchema.FIELD_REFUND_STATUS,
        payment.getRefundStatus() == null ? null : payment.getRefundStatus().getCode());
    putInstantEpochMillis(
        item, PaymentDdbSchema.FIELD_REFUND_REQUESTED_AT, payment.getRefundRequestedAt());
    putInstantEpochMillis(
        item, PaymentDdbSchema.FIELD_REFUND_PROCESSED_AT, payment.getRefundProcessedAt());
    putInstantEpochMillis(
        item, PaymentDdbSchema.FIELD_REFUND_COMPLETED_AT, payment.getRefundCompletedAt());
    putString(item, PaymentDdbSchema.FIELD_REFUND_REASON, payment.getRefundReason());

    return item;
  }

  private static void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value != null && !value.isBlank()) {
      item.put(key, AttributeValue.fromS(value));
    }
  }

  private static void putLong(Map<String, AttributeValue> item, String key, Long value) {
    if (value != null) {
      item.put(key, AttributeValue.fromN(Long.toString(value)));
    }
  }

  private static void putDecimal(Map<String, AttributeValue> item, String key, BigDecimal value) {
    if (value != null) {
      item.put(key, AttributeValue.fromN(value.toPlainString()));
    }
  }

  private static void putInstantEpochMillis(
      Map<String, AttributeValue> item, String key, Instant value) {
    if (value != null) {
      item.put(key, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
    }
  }

  private static Long defaultVer(Long ver) {
    return ver == null ? 0L : ver;
  }
}
