package com.memecommerce.payment.gateway.toss.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.port.usecase.command.ConfirmApplyProviderCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ConfirmTossPaymentCommand {

  private final String paymentKey;
  private final String orderId;
  private final String idempotencyKey;
  private final Long amount;
  private final String currency;           // ISO-4217 ("KRW")

  @Builder(toBuilder = true)
  private ConfirmTossPaymentCommand(
      String paymentKey, String orderId, String idempotencyKey,
      Long amount, String currency) {
    ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("currency", currency);
    ValidationAssert.requirePositive("amount", amount);

    this.orderId = orderId;
    this.paymentKey = paymentKey;
    this.idempotencyKey = idempotencyKey;
    this.amount = amount;
    this.currency = currency;
  }

  public static ConfirmTossPaymentCommand from(ConfirmApplyProviderCommand command){
    return ConfirmTossPaymentCommand.builder()
        .orderId(command.getOrderId())
        .amount(command.getTotalPrice().longValue())
        .paymentKey(command.getPaymentKey())
        .idempotencyKey(command.getIdempotencyKey())
        .currency(command.getCurrency())
        .build();
  }
}
