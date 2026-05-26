package com.memecommerce.cart.domain.entity;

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
    Set<CartItemType> itemType = Set.of(PRODUCT, MEME_EMOJI, EMOJI);
    for (CartItemType item : itemType)
      if (item.getCode().equals(code)) return item;
    throw new IllegalArgumentException();
  }
}