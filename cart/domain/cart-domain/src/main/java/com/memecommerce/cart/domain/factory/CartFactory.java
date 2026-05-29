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
      String thumbnailImageKey, long quantity, 
      BigDecimal unitPrice, Instant now) {

    BigDecimal safeUnitPrice = unitPrice == null ? BigDecimal.ZERO : unitPrice;
    BigDecimal totalPrice = safeUnitPrice.multiply(BigDecimal.valueOf(quantity));

    return Cart.Builder.builder()
        .id(generateId())
        .userSub(userSub)
        .itemType(itemType)
        .itemId(itemId)
        .title(title)
        .thumbnailImageKey(thumbnailImageKey)
        .quantity(quantity)
        .unitPrice(safeUnitPrice)
        .totalPrice(totalPrice)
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
