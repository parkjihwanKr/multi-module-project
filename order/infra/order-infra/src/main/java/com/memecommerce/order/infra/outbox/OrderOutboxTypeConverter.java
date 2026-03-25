package com.memecommerce.order.infra.outbox;

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class OrderOutboxTypeConverter implements AttributeConverter<OrderOutboxType> {

  @Override
  public AttributeValue transformFrom(OrderOutboxType input) {
    String s = (input == null ? OrderOutboxType.TYPE_DEFAULT : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public OrderOutboxType transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return OrderOutboxType.TYPE_DEFAULT;
    return OrderOutboxType.from(av.s());
  }

  @Override
  public EnhancedType<OrderOutboxType> type() {
    return EnhancedType.of(OrderOutboxType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
