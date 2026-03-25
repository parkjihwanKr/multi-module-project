package com.memecommerce.payment.infra.outbox;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PaymentOutboxStatusConverter implements AttributeConverter<PaymentOutboxStatus> {

  @Override
  public AttributeValue transformFrom(
      PaymentOutboxStatus input) {
    return AttributeValue.builder().s(input.name()).build();
  }

  @Override
  public PaymentOutboxStatus transformTo(AttributeValue input) {
    return PaymentOutboxStatus.valueOf(input.s());
  }

  @Override
  public EnhancedType<PaymentOutboxStatus> type() {
    return EnhancedType.of(PaymentOutboxStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
