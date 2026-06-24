package com.memecommerce.order.infra.ddb.converter;

import com.memecommerce.order.domain.entity.OrderType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class OrderTypeConverter implements AttributeConverter<OrderType> {

  @Override
  public AttributeValue transformFrom(OrderType input) {
    return AttributeValue.fromS((input == null ? OrderType.PRODUCT : input).getCode());
  }

  @Override
  public OrderType transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return OrderType.PRODUCT;
    return OrderType.from(av.s());
  }

  @Override
  public EnhancedType<OrderType> type() {
    return EnhancedType.of(OrderType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
