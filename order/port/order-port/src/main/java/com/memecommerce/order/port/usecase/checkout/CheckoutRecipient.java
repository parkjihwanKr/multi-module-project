package com.memecommerce.order.port.usecase.checkout;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CheckoutRecipient {
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

  @Builder
  private CheckoutRecipient(
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    this.recipientName = ValidationAssert.requireNonBlank("recipientName", recipientName);
    this.recipientPhoneNumber =
        ValidationAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
    this.recipientAddress = ValidationAssert.requireNonBlank("recipientAddress", recipientAddress);
    this.shippingMemo = ValidationAssert.trimToNull(shippingMemo);
  }

  public static CheckoutRecipient of(
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo) {
    return CheckoutRecipient.builder()
        .recipientName(recipientName)
        .recipientPhoneNumber(recipientPhoneNumber)
        .recipientAddress(recipientAddress)
        .shippingMemo(shippingMemo)
        .build();
  }
}
