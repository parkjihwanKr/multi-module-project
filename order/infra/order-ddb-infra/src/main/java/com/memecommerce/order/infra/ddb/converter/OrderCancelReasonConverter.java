package com.memecommerce.order.infra.ddb.converter;

import com.memecommerce.order.domain.entity.OrderTerminationReason;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class OrderCancelReasonConverter implements AttributeConverter<OrderTerminationReason> {
  @Override
  public AttributeValue transformFrom(OrderTerminationReason input) {
    String s = (input == null ? OrderTerminationReason.OTHER : input).code();
    return AttributeValue.fromS(s);
  }

  @Override
  public OrderTerminationReason transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return OrderTerminationReason.OTHER;
    return OrderTerminationReason.fromCode(av.s());
  }

  @Override
  public EnhancedType<OrderTerminationReason> type() {
    return EnhancedType.of(OrderTerminationReason.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
