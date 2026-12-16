package com.memecommerce.payment.infra.mapper;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.constants.PaymentOutboxDdbConstants;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import com.memecommerce.payment.port.usecase.result.PaymentOutboxResult;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class PaymentOutboxItemMapper {
  protected PaymentOutboxItemMapper() {}

  public static PaymentOutboxResult toOutbox(Map<String, AttributeValue> item) {
    String id = stringValue(item, PaymentOutboxDdbConstants.FIELD_ID);
    if (id == null || id.isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }

    String statusCode = stringValue(item, PaymentOutboxDdbConstants.FIELD_STATUS);
    PaymentOutboxStatus status =
        statusCode == null ? null : PaymentOutboxStatus.valueOf(statusCode);

    return PaymentOutboxResult.of(
        id,
        stringValue(item, PaymentOutboxDdbConstants.FIELD_EVENT_TYPE),
        PaymentOutboxStatus.transitToPort(status),
        stringValue(item, PaymentOutboxDdbConstants.FIELD_PAYMENT_ID),
        stringValue(item, PaymentOutboxDdbConstants.FIELD_TARGET_TYPE),
        stringValue(item, PaymentOutboxDdbConstants.FIELD_TARGET_ID),
        stringValue(item, PaymentOutboxDdbConstants.FIELD_ORDER_ID),
        stringValue(item, PaymentOutboxDdbConstants.FIELD_ORDERED_SUB),
        stringValue(item, PaymentOutboxDdbConstants.FIELD_IDEMPOTENCY_KEY),
        longValue(item, PaymentOutboxDdbConstants.FIELD_VER),
        instantEpochMillisValue(item, PaymentOutboxDdbConstants.FIELD_CREATED_AT),
        instantEpochMillisValue(item, PaymentOutboxDdbConstants.FIELD_UPDATED_AT));
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    String value = attributeValue.s();
    return (value == null || value.isBlank()) ? null : value;
  }

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  private static Instant instantEpochMillisValue(
      Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }
}
