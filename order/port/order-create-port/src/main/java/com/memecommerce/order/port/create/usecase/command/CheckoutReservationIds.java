package com.memecommerce.order.port.create.usecase.command;

public final class CheckoutReservationIds {
  private static final String DELIMITER = "#";

  private CheckoutReservationIds() {}

  public static String orderProduct(String targetId, String orderId) {
    return targetId + DELIMITER + orderId;
  }
}
