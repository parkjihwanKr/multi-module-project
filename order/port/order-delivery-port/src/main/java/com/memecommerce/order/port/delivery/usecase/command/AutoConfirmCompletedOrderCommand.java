package com.memecommerce.order.port.delivery.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;

public final class AutoConfirmCompletedOrderCommand {
  private final String orderId;

  public AutoConfirmCompletedOrderCommand(String orderId) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
  }

  public String getOrderId() {
    return orderId;
  }

  public static AutoConfirmCompletedOrderCommand of(String orderId) {
    return new AutoConfirmCompletedOrderCommand(orderId);
  }
}
