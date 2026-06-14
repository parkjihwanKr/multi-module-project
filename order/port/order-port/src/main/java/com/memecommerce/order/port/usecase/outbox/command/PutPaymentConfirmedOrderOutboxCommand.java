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
    // 1) 二쇰Ц 寃곗젣 ?깃났 Outbox ?앹꽦???꾩슂???앸퀎媛?寃利?
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);

    // 2) 二쇰Ц 寃곗젣 ?깃났 Outbox 泥섎━???꾩슂???섎웾/寃곗젣媛?寃利?
    this.productQty = ValidationAssert.requireNonNull("productQty", productQty);
    this.paymentId = ValidationAssert.requireNonBlank("paymentId", paymentId);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.amount = ValidationAssert.requireNonNull("amount", amount);
  }

  public static PutPaymentConfirmedOrderOutboxCommand of(
      String orderId, String productId, String orderedSub, String idempotencyKey,
      Long productQty, String paymentId, String paymentKey, Long amount) {
    // 1) 二쇰Ц 寃곗젣 ?깃났 Outbox Command ?앹꽦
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