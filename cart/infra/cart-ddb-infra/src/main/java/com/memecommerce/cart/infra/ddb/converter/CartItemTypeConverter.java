package com.memecommerce.cart.infra.ddb.converter;

import com.memecommerce.cart.domain.entity.CartItemType;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CartItemTypeConverter
    implements AttributeConverter<CartItemType> {

  @Override
  public AttributeValue transformFrom(CartItemType input) {
    String s = (input == null ? CartItemType.PRODUCT : input).getCode();
    return AttributeValue.fromS(s);
  }

  @Override
  public CartItemType transformTo(AttributeValue av) {
    if (av == null || av.s() == null) return CartItemType.PRODUCT;
    return CartItemType.from(av.s());
  }

  @Override
  public EnhancedType<CartItemType> type() {
    return EnhancedType.of(CartItemType.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
