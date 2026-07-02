package com.memecommerce.order.port.usecase.checkout;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CheckOutOrderItemCommand {
  private final String cartItemId;
  private final String targetType;
  private final String targetId;
  private final String itemName;
  private final long quantity;
  private final BigDecimal unitPrice;
  private final BigDecimal totalPrice;

  @Builder
  private CheckOutOrderItemCommand(
      String cartItemId,
      String targetType,
      String targetId,
      String itemName,
      long quantity,
      BigDecimal unitPrice,
      BigDecimal totalPrice) {
    this.cartItemId = ValidationAssert.requireNonBlank("cartItemId", cartItemId);
    this.targetType = ValidationAssert.requireNonBlank("targetType", targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.itemName = ValidationAssert.requireNonBlank("itemName", itemName);
    this.quantity = ValidationAssert.requirePositive("quantity", quantity);
    this.unitPrice = ValidationAssert.requirePositive("unitPrice", unitPrice);
    this.totalPrice = ValidationAssert.requirePositive("totalPrice", totalPrice);
  }

  public static CheckOutOrderItemCommand of(
      String cartItemId,
      String targetType,
      String targetId,
      String itemName,
      long quantity,
      BigDecimal unitPrice,
      BigDecimal totalPrice) {
    return CheckOutOrderItemCommand.builder()
        .cartItemId(cartItemId)
        .targetType(targetType)
        .targetId(targetId)
        .itemName(itemName)
        .quantity(quantity)
        .unitPrice(unitPrice)
        .totalPrice(totalPrice)
        .build();
  }
}
