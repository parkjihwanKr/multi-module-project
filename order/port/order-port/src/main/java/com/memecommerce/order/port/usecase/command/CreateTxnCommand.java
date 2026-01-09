package com.memecommerce.order.port.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateTxnCommand {
  private final String orderId;
  private final String idempotencyKey;

  private final String productId;
  private final long quantity;
  private final String orderedSub;

  private final String prevOrderId;
  private final long prevQuantity;

  private final String expectedPrevIdempotencyKey;

  private final String paymentKey;
  private final String paymentProvider;
  private final String paymentMethod;

  @Builder
  public CreateTxnCommand(
      String orderId, String idempotencyKey, String productId,
      long quantity, String orderedSub, String prevOrderId,
      long prevQuantity, String expectedPrevIdempotencyKey,
      String paymentKey, String paymentProvider, String paymentMethod) {
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.productId = productId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.prevOrderId = prevOrderId;
    this.prevQuantity = prevQuantity;
    this.expectedPrevIdempotencyKey = expectedPrevIdempotencyKey;
    this.paymentKey = paymentKey;
    this.paymentProvider = paymentProvider;
    this.paymentMethod = paymentMethod;
  }

  public static CreateTxnCommand of(
      String orderId, String productId, long quantity, String orderedSub,
      String idempotencyKey, String paymentKey, String paymentProvider, String paymentMethod) {
    return CreateTxnCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .paymentKey(paymentKey)
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .build();
  }
}