package com.memecommerce.order.port.usecase.checkout;

import com.memecommerce.common.contract.ValidationAssert;

public final class CheckoutReservationIds {
  private static final String DELIMITER = "#";

  private CheckoutReservationIds() {}

  public static String orderProduct(String productId, String orderId) {
    return ValidationAssert.requireNonBlank("productId", productId)
        + DELIMITER
        + ValidationAssert.requireNonBlank("orderId", orderId);
  }
}
