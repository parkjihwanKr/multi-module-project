package com.memecommerce.cart.infra.mapper;

import com.memecommerce.cart.domain.entity.Cart;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CartItemMapper {

  public static Map<String, AttributeValue> toItem(Cart cart){
    return null;
  }
}
