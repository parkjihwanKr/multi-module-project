package com.memecommerce.payment.infra.outbox;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PaymentOutboxEventTypeConverter implements AttributeConverter<PaymentOutboxEventType> {

  @Override
  public AttributeValue transformFrom(
      PaymentOutboxEventType input) {
    return AttributeValue.builder().s(input.name()).build();
  }

  @Override
  public PaymentOutboxEventType transformTo(AttributeValue input) {
    return PaymentOutboxEventType.valueOf(input.s());
  }

  @Override
  public EnhancedType<PaymentOutboxEventType> type() {
    return EnhancedType.of(PaymentOutboxEventType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
