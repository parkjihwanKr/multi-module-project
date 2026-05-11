package com.memecommerce.order.port.usecase.outbox.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PutPaymentConfirmedOrderOutboxCommand {

  private final String orderId;
  private final String productId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final Long productQty;
  private final String paymentId;
  private final String paymentKey;
  private final Long amount;

  @Builder
  private PutPaymentConfirmedOrderOutboxCommand(
      String orderId, String productId, String orderedSub, String idempotencyKey,
      Long productQty, String paymentId, String paymentKey, Long amount) {
    // 1) 주문 결제 성공 Outbox 생성에 필요한 식별값 검증
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);

    // 2) 주문 결제 성공 Outbox 처리에 필요한 수량/결제값 검증
    this.productQty = ValidationAssert.requireNonNull("productQty", productQty);
    this.paymentId = ValidationAssert.requireNonBlank("paymentId", paymentId);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.amount = ValidationAssert.requireNonNull("amount", amount);
  }

  public static PutPaymentConfirmedOrderOutboxCommand of(
      String orderId, String productId, String orderedSub, String idempotencyKey,
      Long productQty, String paymentId, String paymentKey, Long amount) {
    // 1) 주문 결제 성공 Outbox Command 생성
    return PutPaymentConfirmedOrderOutboxCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .productQty(productQty)
        .paymentId(paymentId)
        .paymentKey(paymentKey)
        .amount(amount)
        .build();
  }
}