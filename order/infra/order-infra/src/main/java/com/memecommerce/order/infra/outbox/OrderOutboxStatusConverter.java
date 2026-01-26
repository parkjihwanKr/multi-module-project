package com.memecommerce.order.infra.outbox;

import com.memecommerce.order.domain.entity.OrderStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class OrderOutboxStatusConverter implements AttributeConverter<OrderOutboxStatus> {

  @Override
  public AttributeValue transformFrom(OrderOutboxStatus input) {
    String s = (input == null ? OrderOutboxStatus.PENDING : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public OrderOutboxStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return OrderOutboxStatus.PENDING;
    return OrderOutboxStatus.from(av.s());
  }

  @Override
  public EnhancedType<OrderOutboxStatus> type() {
    return EnhancedType.of(OrderOutboxStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
