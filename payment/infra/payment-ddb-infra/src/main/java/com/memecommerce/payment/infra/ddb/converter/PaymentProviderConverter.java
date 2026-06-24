package com.memecommerce.payment.infra.ddb.converter;

import com.memecommerce.payment.domain.entity.PaymentProvider;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PaymentProviderConverter implements AttributeConverter<PaymentProvider> {

  @Override
  public AttributeValue transformFrom(PaymentProvider input) {
    String s = (input == null ? PaymentProvider.TOSS : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public PaymentProvider transformTo(AttributeValue av) {
    if (av == null || av.s() == null)
      return PaymentProvider.TOSS;
    return PaymentProvider.from(av.s());
  }

  @Override
  public EnhancedType<PaymentProvider> type() {
    return EnhancedType.of(PaymentProvider.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
