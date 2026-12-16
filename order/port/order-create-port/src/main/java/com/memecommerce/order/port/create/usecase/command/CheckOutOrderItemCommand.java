package com.memecommerce.order.port.create.usecase.command;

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
    this.cartItemId = cartItemId;
    this.targetType = targetType;
    this.targetId = targetId;
    this.itemName = itemName;
    this.quantity = quantity;
    this.unitPrice = unitPrice;
    this.totalPrice = totalPrice;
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
