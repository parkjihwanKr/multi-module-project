package com.memecommerce.cart.domain.entity;

import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import java.util.Locale;
import java.util.Set;
import lombok.Getter;

@Getter
public enum CartItemType {

  PRODUCT("PRODUCT"),
  MEME_EMOJI("MEME-EMOJI"),
  EMOJI("EMOJI");

  private final String code;

  CartItemType(String code){
    this.code = code;
  }

  public boolean isProduct() {
    return this == PRODUCT;
  }

  public boolean isMemeEmoji() {
    return this == MEME_EMOJI;
  }

  public boolean isEmoji(){
    return this == EMOJI;
  }

  public static CartItemType from(String code){
    if (code == null || code.isBlank())
      throw new CartCustomException(CartExceptionCode.REQUIRED_CART_ITEM_TYPE);

    String normalized = code.trim()
        .toUpperCase(Locale.ROOT)
        .replace('-', '_')
        .replace(' ', '_');
    Set<CartItemType> itemType = Set.of(PRODUCT, MEME_EMOJI, EMOJI);
    for (CartItemType item : itemType)
      if (item.name().equals(normalized)
          || item.getCode().replace('-', '_').equals(normalized)) {
        return item;
      }
    throw new CartCustomException(CartExceptionCode.UNSUPPORTED_CART_ITEM_TYPE);
  }
}
