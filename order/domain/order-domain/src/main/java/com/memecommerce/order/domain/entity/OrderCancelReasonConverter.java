package com.memecommerce.order.domain.entity;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class OrderCancelReasonConverter implements AttributeConverter<CancelReason> {
  @Override
  public AttributeValue transformFrom(CancelReason input) {
    String s = (input == null ? CancelReason.OTHER : input).code();
    return AttributeValue.fromS(s);
  }

  @Override
  public CancelReason transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return CancelReason.OTHER;
    return CancelReason.fromCode(av.s());
  }

  @Override
  public EnhancedType<CancelReason> type() {
    return EnhancedType.of(CancelReason.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
