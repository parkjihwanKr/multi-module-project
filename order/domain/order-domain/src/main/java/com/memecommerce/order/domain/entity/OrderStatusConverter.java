package com.memecommerce.order.domain.entity; // 프로젝트 패키지에 맞춰 조정

import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class OrderStatusConverter implements AttributeConverter<OrderStatus> {

  @Override
  public AttributeValue transformFrom(OrderStatus input) {
    String s = (input == null ? OrderStatus.PAYMENT_PENDING : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public OrderStatus transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return OrderStatus.PAYMENT_PENDING;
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
