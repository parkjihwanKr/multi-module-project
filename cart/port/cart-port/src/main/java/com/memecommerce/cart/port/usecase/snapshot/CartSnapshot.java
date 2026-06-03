package com.memecommerce.cart.port.usecase.snapshot;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartItemType;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CartSnapshot {
  private final String id;
  private final String itemId;
  private final Long quantity;
  private final Instant createdAt;
  private final String userSub;
  private final String itemType;

  @Builder
  private CartSnapshot(
      String id, String itemId, Long quantity,
      Instant createdAt, String userSub, CartItemType itemType) {
    this.id = id;
    this.itemId = itemId;
    this.quantity = quantity;
    this.createdAt = createdAt;
    this.userSub = userSub;
    this.itemType = itemType.getCode();
  }

  public static List<CartSnapshot> listOf(List<Cart> carts){
    return carts.stream().map(CartSnapshot::from).toList();
  }

  public static CartSnapshot from(Cart cart){
    return CartSnapshot.builder()
        .id(cart.getId())
        .itemId(cart.getItemId())
        .createdAt(cart.getCreatedAt())
        .quantity(cart.getQuantity())
        .userSub(cart.getUserSub())
        .itemType(cart.getItemType())
        .build();
  }
}
