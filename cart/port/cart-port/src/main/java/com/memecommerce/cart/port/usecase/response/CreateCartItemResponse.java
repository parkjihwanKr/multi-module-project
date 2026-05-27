package com.memecommerce.cart.port.usecase.response;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartItemType;
import com.memecommerce.common.utils.UseCaseSupport;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCartItemResponse {

  private final String id;
  private final String userSub;
  private final CartItemType itemType;
  private final String itemId;
  private final String title;
  private final String thumbnailImageKey;
  private final long quantity;
  private final BigDecimal unitPrice;
  private final BigDecimal totalPrice;
  private final boolean selected;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private CreateCartItemResponse(
      String id,
      String userSub,
      CartItemType itemType,
      String itemId,
      String title,
      String thumbnailImageKey,
      long quantity,
      BigDecimal unitPrice,
      BigDecimal totalPrice,
      boolean selected,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.userSub = userSub;
    this.itemType = itemType;
    this.itemId = itemId;
    this.title = title;
    this.thumbnailImageKey = thumbnailImageKey;
    this.quantity = quantity;
    this.unitPrice = unitPrice;
    this.totalPrice = totalPrice;
    this.selected = selected;
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
  }

  public static CreateCartItemResponse from(Cart cart) {
    return CreateCartItemResponse.builder()
        .id(cart.getId())
        .userSub(cart.getUserSub())
        .itemType(cart.getItemType())
        .itemId(cart.getItemId())
        .title(cart.getTitle())
        .thumbnailImageKey(cart.getThumbnailImageKey())
        .quantity(cart.getQuantity())
        .unitPrice(cart.getUnitPrice())
        .totalPrice(cart.getTotalPrice())
        .selected(cart.isSelected())
        .createdAt(cart.getCreatedAt())
        .updatedAt(cart.getUpdatedAt())
        .build();
  }
}