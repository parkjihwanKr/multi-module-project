package com.memecommerce.payment.infra.mapper;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.infra.constants.PaymentOutboxDdbConstants;
import com.memecommerce.payment.infra.outbox.PaymentOutboxStatus;
import com.memecommerce.payment.port.usecase.result.PaymentOutboxResult;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public abstract class PaymentOutboxItemMapper {
  protected PaymentOutboxItemMapper() {}

  public static PaymentOutboxResult toOutbox(Map<String, AttributeValue> item) {
    String id = PaymentItemMapper.stringValue(item, PaymentOutboxDdbConstants.FIELD_ID);
    if (id == null || id.isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }

    String statusCode = PaymentItemMapper.stringValue(item, PaymentOutboxDdbConstants.FIELD_STATUS);
    PaymentOutboxStatus status =
        statusCode == null ? null : PaymentOutboxStatus.valueOf(statusCode);

    return PaymentOutboxResult.of(
        id,
        PaymentItemMapper.stringValue(item, PaymentOutboxDdbConstants.FIELD_EVENT_TYPE),
        PaymentOutboxStatus.transitToPort(status),
        PaymentItemMapper.stringValue(item, PaymentOutboxDdbConstants.FIELD_PAYMENT_ID),
        PaymentItemMapper.stringValue(item, PaymentOutboxDdbConstants.FIELD_TARGET_TYPE),
        PaymentItemMapper.stringValue(item, PaymentOutboxDdbConstants.FIELD_TARGET_ID),
        PaymentItemMapper.stringValue(item, PaymentOutboxDdbConstants.FIELD_ORDER_ID),
        PaymentItemMapper.longValue(item, PaymentOutboxDdbConstants.FIELD_VER),
        PaymentItemMapper.instantEpochMillisValue(item, PaymentOutboxDdbConstants.FIELD_CREATED_AT),
        PaymentItemMapper.instantEpochMillisValue(item, PaymentOutboxDdbConstants.FIELD_UPDATED_AT));
  }
}
