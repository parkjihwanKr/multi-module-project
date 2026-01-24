package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConfirmCommand {
  private final String orderId;
  private final String idempotencyKey;

  private final String provider;
  private final String paymentKey;
  private final String currency;
  private final Long amount;

  public static PaymentConfirmSpec toConfirmSpec(
      ConfirmCommand command, String productId, Long productQty, String provider){
    return PaymentConfirmSpec.builder()
        .orderId(command.getOrderId())
        .idempotencyKey(command.getIdempotencyKey())
        .productId(productId)
        .productPrice(BigDecimal.valueOf(command.getAmount()))
        .paymentKey(command.getPaymentKey())
        .productQuantity(productQty)
        .currency(command.getCurrency())
        .provider(provider)
        .build();
  }

  public static ConfirmTxnCommand toConfirmTxnCommand(
      Payment payment, String orderId, String idempotencyKey){
    return ConfirmTxnCommand.builder()
        .payment(payment)
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
