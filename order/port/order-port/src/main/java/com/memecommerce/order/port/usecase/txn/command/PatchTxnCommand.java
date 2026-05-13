package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.order.port.usecase.outbox.command.PutPaymentConfirmedOrderOutboxCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchTxnCommand {
  private final String orderId;
  private final String idempotencyKey;
  private final Long expectedVer;

  private final String productId;
  private final long quantity;
  private final String orderedSub;

  private final String prevOrderId;
  private final long prevQuantity;

  private final String expectedPrevIdempotencyKey;

  private final String paymentKey;
  private final String paymentId;
  private final String paymentProvider;
  private final String paymentMethod;
  private final Long amount;
  private final String currency;

  // (옵션) 트랜잭션에 함께 기록할 refund outbox 의도
  private final RefundOutboxCommand refundOutboxCommand;

  @Builder
  private PatchTxnCommand(
      String orderId, String idempotencyKey, Long expectedVer, String productId,
      long quantity, String orderedSub, String prevOrderId,
      long prevQuantity, String expectedPrevIdempotencyKey,
      String paymentKey, String paymentId, String paymentProvider, String paymentMethod,
      Long amount, String currency,
      RefundOutboxCommand refundOutboxCommand) {
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.expectedVer = expectedVer;
    this.productId = productId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.prevOrderId = prevOrderId;
    this.prevQuantity = prevQuantity;
    this.expectedPrevIdempotencyKey = expectedPrevIdempotencyKey;
    this.paymentKey = paymentKey;
    this.paymentId = paymentId;
    this.paymentProvider = paymentProvider;
    this.paymentMethod = paymentMethod;
    this.amount = amount;
    this.currency = currency;
    this.refundOutboxCommand = refundOutboxCommand;
  }

  public static PatchTxnCommand of(
      String orderId, String productId, long quantity, String orderedSub,
      String idempotencyKey, String paymentKey, String paymentProvider, String paymentMethod,
      Long amount, String currency) {
    return of(
        orderId, productId, quantity, orderedSub, idempotencyKey, null,
        paymentKey, paymentProvider, paymentMethod, amount, currency);
  }

  public static PatchTxnCommand of(
      String orderId, String productId, long quantity, String orderedSub,
      String idempotencyKey, Long expectedVer, String paymentKey, String paymentProvider,
      String paymentMethod, Long amount, String currency) {
    return PatchTxnCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .expectedVer(expectedVer)
        .paymentKey(paymentKey)
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .amount(amount)
        .currency(currency)
        .refundOutboxCommand(null)
        .build();
  }

  public static PatchTxnCommand ofRefund(
      String orderId, String productId, long quantity, String orderedSub,
      String idempotencyKey, String paymentKey, String paymentProvider, String paymentMethod,
      Long amount, String currency,
      RefundOutboxCommand refundOutboxCommand) {
    return PatchTxnCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .paymentKey(paymentKey)
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .amount(amount)
        .currency(currency)
        .refundOutboxCommand(refundOutboxCommand)
        .build();
  }

  public boolean hasRefund() {
    return refundOutboxCommand != null;
  }

  public static PatchTxnCommand from(PutPaymentConfirmedOrderOutboxCommand command){
    return PatchTxnCommand.builder()
        .orderId(command.getOrderId())
        .productId(command.getProductId())
        .quantity(command.getProductQty())
        .orderedSub(command.getOrderedSub())
        .idempotencyKey(command.getIdempotencyKey())
        .expectedVer(null)
        .paymentId(command.getPaymentId())
        .paymentKey(command.getPaymentKey())
        .paymentProvider("TOSS")
        .paymentMethod(null)
        .amount(command.getAmount())
        .currency("KRW")
        .refundOutboxCommand(null)
        .build();
  }
}
