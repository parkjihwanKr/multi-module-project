package com.memecommerce.payment.infra.ddb.mapper;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentItemTargetType;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.ddb.schema.PaymentDdbSchema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class PaymentItemMapper {
  protected PaymentItemMapper() {}

  public static Payment toDomain(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }

    String id = stringValue(attrs, PaymentDdbSchema.FIELD_ID);
    if (id == null || id.isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }

    return Payment.builder()
        .id(id)
        .itemTargetType(
            PaymentItemTargetType.from(stringValue(attrs, PaymentDdbSchema.FIELD_ITEM_TARGET_TYPE)))
        .targetId(resolveTargetId(attrs, id))
        .sub(stringValue(attrs, PaymentDdbSchema.FIELD_SUB))
        .status(statusValue(attrs, PaymentDdbSchema.FIELD_STATUS))
        .createdAt(instantEpochMillisValue(attrs, PaymentDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(attrs, PaymentDdbSchema.FIELD_UPDATED_AT))
        .ver(longValue(attrs, PaymentDdbSchema.FIELD_VER))
        .targetItemId(stringValue(attrs, PaymentDdbSchema.FIELD_TARGET_ITEM_ID))
        .productQty(longValue(attrs, PaymentDdbSchema.FIELD_PRODUCT_QTY))
        .amount(decimalValue(attrs, PaymentDdbSchema.FIELD_AMOUNT))
        .currency(stringValue(attrs, PaymentDdbSchema.FIELD_CURRENCY))
        .provider(providerValue(attrs, PaymentDdbSchema.FIELD_PROVIDER))
        .paymentMethod(stringValue(attrs, PaymentDdbSchema.FIELD_PAYMENT_METHOD))
        .paymentIntentId(stringValue(attrs, PaymentDdbSchema.FIELD_PAYMENT_INTENT_ID))
        .receiptUrl(stringValue(attrs, PaymentDdbSchema.FIELD_RECEIPT_URL))
        .paymentKeyId(stringValue(attrs, PaymentDdbSchema.FIELD_PAYMENT_KEY_ID))
        .providerStatus(stringValue(attrs, PaymentDdbSchema.FIELD_PROVIDER_STATUS))
        .approvedAt(instantEpochMillisValue(attrs, PaymentDdbSchema.FIELD_APPROVED_AT))
        .refundStatus(refundStatusValue(attrs, PaymentDdbSchema.FIELD_REFUND_STATUS))
        .refundRequestedAt(
            instantEpochMillisValue(attrs, PaymentDdbSchema.FIELD_REFUND_REQUESTED_AT))
        .refundProcessedAt(
            instantEpochMillisValue(attrs, PaymentDdbSchema.FIELD_REFUND_PROCESSED_AT))
        .refundCompletedAt(
            instantEpochMillisValue(attrs, PaymentDdbSchema.FIELD_REFUND_COMPLETED_AT))
        .refundReason(stringValue(attrs, PaymentDdbSchema.FIELD_REFUND_REASON))
        .requestedRefundAmount(longValue(attrs, "requestedRefundAmount"))
        .build();
  }

  protected static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    String value = attributeValue.s();
    return (value == null || value.isBlank()) ? null : value;
  }

  private static String resolveTargetId(Map<String, AttributeValue> attrs, String id) {
    String targetId = stringValue(attrs, PaymentDdbSchema.FIELD_TARGET_ID);
    if (targetId != null) return targetId;
    int separator = id == null ? -1 : id.indexOf('#');
    return separator < 0 || separator == id.length() - 1 ? id : id.substring(separator + 1);
  }

  protected static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  protected static BigDecimal decimalValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return new BigDecimal(attributeValue.n());
  }

  protected static Instant instantEpochMillisValue(
      Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  protected static PaymentStatus statusValue(Map<String, AttributeValue> item, String fieldName) {
    String statusCode = stringValue(item, fieldName);
    return statusCode == null ? null : PaymentStatus.parsePaymentStatus(statusCode);
  }

  protected static RefundStatus refundStatusValue(
      Map<String, AttributeValue> item, String fieldName) {
    String statusCode = stringValue(item, fieldName);
    return statusCode == null ? null : RefundStatus.parseRefundStatus(statusCode);
  }

  protected static PaymentProvider providerValue(
      Map<String, AttributeValue> item, String fieldName) {
    String providerCode = stringValue(item, fieldName);
    return providerCode == null ? null : PaymentProvider.parsePaymentProvider(providerCode);
  }
}
