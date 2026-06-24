package com.memecommerce.order.infra.ddb.converter;

import com.memecommerce.order.domain.entity.OrderStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class OrderStatusConverter implements AttributeConverter<OrderStatus> {

  @Override
  public AttributeValue transformFrom(OrderStatus input) {
    String s = (input == null ? OrderStatus.PREPARE : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public OrderStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return OrderStatus.PREPARE;
    return OrderStatus.from(av.s());
  }

  @Override
  public EnhancedType<OrderStatus> type() {
    return EnhancedType.of(OrderStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
