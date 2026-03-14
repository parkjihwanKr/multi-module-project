package com.memecommerce.payment.port.usecase.command.provider.toss;

import com.memecommerce.payment.port.usecase.command.provider.RefundProviderCommand;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CancelTossPaymentCommand {
  private final String orderId;
  private final String paymentKey;
  private final String idempotencyKey;
  private final BigDecimal cancelAmount;
  private final String cancelReason;

  @Builder
  private CancelTossPaymentCommand(
      String orderId, String paymentKey,
      String idempotencyKey, BigDecimal cancelAmount, String cancelReason){
    this.orderId = orderId;
    this.paymentKey = paymentKey;
    this.idempotencyKey = idempotencyKey;
    this.cancelAmount = cancelAmount;
    this.cancelReason = cancelReason;
  }

  public static CancelTossPaymentCommand from(RefundProviderCommand command){
    return CancelTossPaymentCommand.builder()
        .orderId(command.getOrderId())
        .paymentKey(command.getPaymentKey())
        .idempotencyKey(command.getIdempotencyKey())
        .cancelReason(command.getCancelReason())
        .cancelAmount(command.getCancelAmount())
        .build();
  }
}
