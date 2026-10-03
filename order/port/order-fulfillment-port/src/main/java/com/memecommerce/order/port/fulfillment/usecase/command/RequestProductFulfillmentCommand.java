package com.memecommerce.order.port.fulfillment.usecase.command;

public record RequestProductFulfillmentCommand(
    String orderId, String sellerSub, String idempotencyKey) {
  public RequestProductFulfillmentCommand {
    if (orderId == null
        || orderId.isBlank()
        || sellerSub == null
        || sellerSub.isBlank()
        || idempotencyKey == null
        || idempotencyKey.isBlank())
      throw new IllegalArgumentException("orderId, sellerSub, idempotencyKey are required");
  }
}
