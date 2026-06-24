package com.memecommerce.payment.infra.ddb.converter;

import com.memecommerce.payment.domain.entity.PaymentTargetType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PaymentTargetTypeConverter implements AttributeConverter<PaymentTargetType> {
  @Override
  public AttributeValue transformFrom(PaymentTargetType input) {
    return AttributeValue.builder().s(input == null ? null : input.getCode()).build();
  }

  @Override
  public PaymentTargetType transformTo(AttributeValue input) {
    return input == null ? null : PaymentTargetType.from(input.s());
  }

  @Override
  public EnhancedType<PaymentTargetType> type() {
    return EnhancedType.of(PaymentTargetType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
