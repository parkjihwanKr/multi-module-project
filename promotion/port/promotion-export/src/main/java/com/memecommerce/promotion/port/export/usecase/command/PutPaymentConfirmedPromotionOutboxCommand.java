package com.memecommerce.promotion.port.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class PutPaymentConfirmedPromotionOutboxCommand {

  private final String orderId;
  private final String targetId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String nextStatus;
  private final Long productQty;
  private final String paymentId;
  private final String paymentKey;
  private final Long amount;
  private final String currency;

  @Builder
  private PutPaymentConfirmedPromotionOutboxCommand(
      String orderId, String targetId, String orderedSub,
      String idempotencyKey, String nextStatus, Long productQty, String paymentId,
      String paymentKey, Long amount, String currency) {
    this.orderId = requireNonBlank("orderId", orderId);
    this.targetId = requireNonBlank("targetId", targetId);
    this.orderedSub = requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey = requireNonBlank("idempotencyKey", idempotencyKey);
    this.nextStatus = requireNonBlank("nextStatus", nextStatus);
    this.productQty = requirePositive("productQty", productQty);
    this.paymentId = requireNonBlank("paymentId", paymentId);
    this.paymentKey = requireNonBlank("paymentKey", paymentKey);
    this.amount = requirePositive("amount", amount);
    this.currency = currency == null || currency.isBlank() ? "KRW" : currency;
  }

  public static PutPaymentConfirmedPromotionOutboxCommand of(
      String orderId, String targetId, String orderedSub, String idempotencyKey, String nextStatus,
      Long productQty, String paymentId, String paymentKey, Long amount) {
    return of(orderId, targetId, orderedSub, idempotencyKey, nextStatus, productQty, paymentId, paymentKey,
        amount, "KRW");
  }

  public static PutPaymentConfirmedPromotionOutboxCommand of(
      String orderId, String targetId, String orderedSub, String idempotencyKey, String nextStatus,
      Long productQty, String paymentId, String paymentKey, Long amount, String currency) {
    return PutPaymentConfirmedPromotionOutboxCommand.builder()
        .orderId(orderId)
        .targetId(targetId)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .nextStatus(nextStatus)
        .productQty(productQty)
        .paymentId(paymentId)
        .paymentKey(paymentKey)
        .amount(amount)
        .currency(currency)
        .build();
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }

  private static Long requirePositive(String fieldName, Long value) {
    if (value == null || value <= 0) {
      throw new IllegalArgumentException(fieldName + " must be positive");
    }
    return value;
  }
}
