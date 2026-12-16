package com.memecommerce.order.port.fulfillment.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;

public record RequestProductFulfillmentCommand(
    String orderId, String sellerSub, String idempotencyKey) {
  public RequestProductFulfillmentCommand {
    orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    sellerSub = ValidationAssert.requireNonBlank("sellerSub", sellerSub);
    idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
  }

  public static RequestProductFulfillmentCommand of(
      String orderId, String sellerSub, String idempotencyKey) {
    return new RequestProductFulfillmentCommand(orderId, sellerSub, idempotencyKey);
  }
}
