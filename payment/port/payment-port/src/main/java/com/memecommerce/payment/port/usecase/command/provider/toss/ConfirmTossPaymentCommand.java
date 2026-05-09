package com.memecommerce.payment.port.usecase.command.provider.toss;

import com.memecommerce.common.contract.ValidationAssert;

import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.command.provider.ConfirmApplyProviderCommand;
import lombok.Builder;
import lombok.Getter;

/**
 * Toss 寃곗젣 ?뺤젙(Confirm) ?낅젰 ?ㅽ럺.
 * - Handler/Service 寃쎄퀎?먯꽌 寃利앸맂 媛믪쓣 ?꾨떖?섍린 ?꾪븳 遺덈? VO
 * - Payment ?뷀떚???꾨뱶 ?ㅻ깄?룰낵 1:1 留ㅽ븨?섎룄濡??ㅼ씠諛?留욎땄
 */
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
    PaymentAssert.requirePositiveAmount("amount", amount);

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
