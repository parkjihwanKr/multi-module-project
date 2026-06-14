package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.order.port.usecase.outbox.command.PutPaymentConfirmedOrderOutboxCommand;
import java.math.BigDecimal;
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
  private final BigDecimal totalPrice;
  private final String currency;

  // (?듭뀡) ?몃옖??뀡???④퍡 湲곕줉??refund outbox ?섎룄
  private final RefundOutboxCommand refundOutboxCommand;

  @Builder
  private PatchTxnCommand(
      String orderId, String idempotencyKey, Long expectedVer, String productId,
      long quantity, String orderedSub, String prevOrderId,
      long prevQuantity, String expectedPrevIdempotencyKey,
      String paymentKey, String paymentId, String paymentProvider, String paymentMethod,
      Long amount, BigDecimal totalPrice, String currency,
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
    this.totalPrice = totalPrice;
    this.currency = currency;
    this.refundOutboxCommand = refundOutboxCommand;
  }

  public static PatchTxnCommand of(
      String orderId, String productId, long quantity, String orderedSub,
      String idempotencyKey, String paymentKey, String paymentProvider, String paymentMethod,
      BigDecimal totalPrice, String currency) {
    return of(
        orderId, productId, quantity, orderedSub, idempotencyKey, null,
        paymentKey, paymentProvider, paymentMethod, totalPrice, currency);
  }

  public static PatchTxnCommand of(
      String orderId, String productId, long quantity, String orderedSub,
      String idempotencyKey, Long expectedVer, String paymentKey, String paymentProvider,
      String paymentMethod, BigDecimal totalPrice, String currency) {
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
        .amount(toAmount(totalPrice))
        .totalPrice(totalPrice)
        .currency(currency)
        .refundOutboxCommand(null)
        .build();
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
        .totalPrice(BigDecimal.valueOf(command.getAmount()))
        .currency("KRW")
        .refundOutboxCommand(null)
        .build();
  }

  private static Long toAmount(BigDecimal totalPrice) {
    return totalPrice == null ? null : totalPrice.longValueExact();
  }
}
