package com.memecommerce.product.port.stream.event.usecase.command;

public final class RegisterProductSaleScheduleCommand {
  private final String productId;

  private RegisterProductSaleScheduleCommand(String productId) {
    this.productId = requireText("productId", productId);
  }

  public static RegisterProductSaleScheduleCommand of(String productId) {
    return new RegisterProductSaleScheduleCommand(productId);
  }

  public String getProductId() {
    return productId;
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }
}
