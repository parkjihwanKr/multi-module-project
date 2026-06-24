package com.memecommerce.payment.infra.ddb.converter;

import com.memecommerce.payment.domain.entity.PaymentProviderStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PaymentProviderStatusConverter implements AttributeConverter<PaymentProviderStatus> {
  @Override
  public AttributeValue transformFrom(PaymentProviderStatus input) {
    return AttributeValue.fromS((input == null ? PaymentProviderStatus.UNKNOWN : input).getCode());
  }

  @Override
  public PaymentProviderStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return PaymentProviderStatus.UNKNOWN;
    return PaymentProviderStatus.from(av.s());
  }

  @Override
  public EnhancedType<PaymentProviderStatus> type() {
    return EnhancedType.of(PaymentProviderStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
