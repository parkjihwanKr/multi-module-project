package com.memecommerce.order.port.usecase.txn.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateTxnCommand {
  private final String orderId;
  private final String idempotencyKey;

  private final String targetId;
  private final long quantity;
  private final String orderedSub;

  private final String prevOrderId;
  private final long prevQuantity;

  private final String expectedPrevIdempotencyKey;

  private final String paymentKey;
  private final String paymentProvider;
  private final String paymentMethod;
  private final Long amount;
  private final String currency;

  @Builder
  private CreateTxnCommand(
      String orderId,
      String idempotencyKey,
      String targetId,
      long quantity,
      String orderedSub,
      String prevOrderId,
      long prevQuantity,
      String expectedPrevIdempotencyKey,
      String paymentKey,
      String paymentProvider,
      String paymentMethod,
      Long amount,
      String currency) {
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.targetId = targetId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.prevOrderId = prevOrderId;
    this.prevQuantity = prevQuantity;
    this.expectedPrevIdempotencyKey = expectedPrevIdempotencyKey;
    this.paymentKey = paymentKey;
    this.paymentProvider = paymentProvider;
    this.paymentMethod = paymentMethod;
    this.amount = amount;
    this.currency = currency;
  }

  public static CreateTxnCommand of(
      String orderId,
      String targetId,
      long quantity,
      String orderedSub,
      String idempotencyKey,
      String paymentKey,
      String paymentProvider,
      String paymentMethod,
      Long amount,
      String currency) {
    return CreateTxnCommand.builder()
        .orderId(orderId)
        .targetId(targetId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .paymentKey(paymentKey)
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .amount(amount)
        .currency(currency)
        .build();
  }
}
