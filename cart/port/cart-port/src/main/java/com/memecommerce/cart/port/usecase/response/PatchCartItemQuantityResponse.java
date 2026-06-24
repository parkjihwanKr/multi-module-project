package com.memecommerce.cart.port.usecase.response;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.common.contract.response.UseCaseSupport;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchCartItemQuantityResponse {
  private final String id;
  private final long quantity;
  private final String unitPrice;
  private final String totalPrice;
  private final boolean selected;
  private final String updatedAt;

  @Builder
  private PatchCartItemQuantityResponse(
      String id,
      long quantity,
      String unitPrice,
      String totalPrice,
      boolean selected,
      String updatedAt) {
    this.id = id;
    this.quantity = quantity;
    this.unitPrice = unitPrice;
    this.totalPrice = totalPrice;
    this.selected = selected;
    this.updatedAt = updatedAt;
  }

  public static PatchCartItemQuantityResponse from(Cart cart) {
    return PatchCartItemQuantityResponse.builder()
        .id(cart.getId())
        .quantity(cart.getQuantity())
        .unitPrice(cart.getUnitPrice().toPlainString())
        .totalPrice(cart.getTotalPrice().toPlainString())
        .selected(cart.isSelected())
        .updatedAt(UseCaseSupport.isoInstant(cart.getUpdatedAt()))
        .build();
  }
}
