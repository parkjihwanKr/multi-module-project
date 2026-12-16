package com.memecommerce.cart.domain.factory;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartItemType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class CartFactory {
  public Cart of(
      String userSub, CartItemType itemType,
      String itemId, String title,
      String thumbnailImageKey, BigDecimal unitPrice, Instant now) {

    return Cart.builder()
        .id(generateId())
        .userSub(userSub)
        .itemType(itemType)
        .itemId(itemId)
        .title(title)
        .thumbnailImageKey(thumbnailImageKey)
        .unitPrice(unitPrice)
        .selected(true)
        .createdAt(now)
        .updatedAt(now)
        .ver(1L)
        .build();
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }
}
