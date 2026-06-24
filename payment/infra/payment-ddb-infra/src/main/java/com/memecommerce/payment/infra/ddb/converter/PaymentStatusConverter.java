package com.memecommerce.payment.infra.ddb.converter;

import com.memecommerce.payment.domain.entity.PaymentStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PaymentStatusConverter implements AttributeConverter<PaymentStatus> {
  @Override
  public AttributeValue transformFrom(PaymentStatus input) {
    String s = (input == null ? PaymentStatus.PENDING : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public PaymentStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return PaymentStatus.PENDING;
    return PaymentStatus.from(av.s());
  }

  @Override
  public EnhancedType<PaymentStatus> type() {
    return EnhancedType.of(PaymentStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }

}
