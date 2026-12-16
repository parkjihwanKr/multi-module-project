package com.memecommerce.cart.port.export.snapshot;

import com.memecommerce.cart.domain.entity.Cart;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CartSnapshot {
  private final String id;
  private final String itemId;
  private final String title;
  private final Instant createdAt;
  private final String userSub;
  private final String itemType;
  private final String unitPrice;
  private final String status;

  @Builder
  public CartSnapshot(
      String id, String itemId, String title, Instant createdAt,
      String userSub, String itemType, String unitPrice, String status) {
    this.id = id;
    this.itemId = itemId;
    this.title = title;
    this.createdAt = createdAt;
    this.userSub = userSub;
    this.itemType = itemType;
    this.unitPrice = unitPrice;
    this.status = status;
  }

  public static List<CartSnapshot> listOf(List<Cart> carts){
    return carts.stream().map(CartSnapshot::from).toList();
  }

  public static CartSnapshot from(Cart cart){
    return CartSnapshot.builder()
        .id(cart.getId())
        .itemId(cart.getItemId())
        .title(cart.getTitle())
        .createdAt(cart.getCreatedAt())
        .userSub(cart.getUserSub())
        .itemType(cart.getItemType().getCode())
        .unitPrice(String.valueOf(cart.getUnitPrice()))
        .status(cart.getStatus().name())
        .build();
  }
}
