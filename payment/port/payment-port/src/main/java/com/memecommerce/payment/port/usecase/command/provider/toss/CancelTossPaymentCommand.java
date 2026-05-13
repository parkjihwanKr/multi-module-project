package com.memecommerce.payment.port.usecase.command.provider.toss;

import com.memecommerce.common.contract.ValidationAssert;

import com.memecommerce.payment.port.usecase.command.provider.RefundOrderProviderCommand;
import com.memecommerce.payment.port.usecase.command.provider.RefundPromotionProviderCommand;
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
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.paymentKey = ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    this.idempotencyKey =
        idempotencyKey == null ? null : ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.cancelAmount = cancelAmount;
    this.cancelReason = ValidationAssert.requireNonBlank("cancelReason", cancelReason);
  }

  public static CancelTossPaymentCommand from(RefundOrderProviderCommand command){
    return CancelTossPaymentCommand.builder()
        .orderId(command.getOrderId())
        .paymentKey(command.getPaymentKey())
        .idempotencyKey(command.getIdempotencyKey())
        .cancelReason(command.getCancelReason())
        .cancelAmount(command.getCancelAmount())
        .build();
  }

  public static CancelTossPaymentCommand from(RefundPromotionProviderCommand command){
    return CancelTossPaymentCommand.builder()
        .orderId(command.getPromotionId())
        .paymentKey(command.getPaymentKey())
        .idempotencyKey(command.getIdempotencyKey())
        .cancelReason(command.getCancelReason())
        .cancelAmount(command.getCancelAmount())
        .build();
  }
}
