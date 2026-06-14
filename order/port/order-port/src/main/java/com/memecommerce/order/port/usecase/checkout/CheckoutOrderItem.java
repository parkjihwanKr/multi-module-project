package com.memecommerce.order.port.usecase.checkout;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.order.port.usecase.checkout.response.CreateOrderFromCartResponse;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CheckoutOrderItem {
  private final String cartItemId;
  private final String productId;
  private final String itemName;
  private final long quantity;
  private final BigDecimal unitPrice;
  private final BigDecimal totalPrice;

  @Builder
  private CheckoutOrderItem(
      String cartItemId,
      String productId,
      String itemName,
      long quantity,
      BigDecimal unitPrice,
      BigDecimal totalPrice) {
    this.cartItemId = ValidationAssert.requireNonBlank("cartItemId", cartItemId);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.itemName = ValidationAssert.requireNonBlank("itemName", itemName);
    this.quantity = ValidationAssert.requirePositive("quantity", quantity);
    this.unitPrice = ValidationAssert.requirePositive("unitPrice", unitPrice);
    this.totalPrice = ValidationAssert.requirePositive("totalPrice", totalPrice);
  }

  public static CheckoutOrderItem of(
      String cartItemId,
      String productId,
      String itemName,
      long quantity,
      BigDecimal unitPrice,
      BigDecimal totalPrice) {
    return CheckoutOrderItem.builder()
        .cartItemId(cartItemId)
        .productId(productId)
        .itemName(itemName)
        .quantity(quantity)
        .unitPrice(unitPrice)
        .totalPrice(totalPrice)
        .build();
  }

  public CreateOrderFromCartResponse.Item toResponseItem() {
    return CreateOrderFromCartResponse.Item.builder()
        .cartItemId(cartItemId)
        .productId(productId)
        .itemName(itemName)
        .quantity(quantity)
        .unitPrice(unitPrice)
        .totalPrice(totalPrice)
        .build();
  }
}
