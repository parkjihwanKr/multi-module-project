package com.memecommerce.payment.infra.ddb.converter;

import com.memecommerce.payment.domain.entity.RefundStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class RefundStatusConverter implements AttributeConverter<RefundStatus> {

  @Override
  public AttributeValue transformFrom(RefundStatus input) {
    String s = (input == null ? RefundStatus.NONE : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public RefundStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return RefundStatus.NONE;
    return RefundStatus.from(av.s());
  }

  @Override
  public EnhancedType<RefundStatus> type() {
    return EnhancedType.of(RefundStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}

