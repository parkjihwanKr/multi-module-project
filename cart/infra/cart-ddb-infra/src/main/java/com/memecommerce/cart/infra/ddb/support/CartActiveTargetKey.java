package com.memecommerce.cart.infra.ddb.support;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartItemType;

public final class CartActiveTargetKey {
  private CartActiveTargetKey() {}

  public static String idOf(Cart cart) {
    return idOf(cart.getUserSub(), cart.getItemType(), cart.getItemId());
  }

  public static String idOf(String sub, CartItemType type, String itemId) {
    return "CART_ACTIVE#" + sub + "#" + type.getCode() + "#" + itemId;
  }

  public static String targetOf(Cart cart) {
    return cart.getItemType().getCode() + "#" + cart.getItemId();
  }
}
