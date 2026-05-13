package com.memecommerce.payment.port.usecase.command.provider;

import com.memecommerce.common.contract.ValidationAssert;

import com.memecommerce.payment.domain.support.PaymentAssert;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundOrderProviderCommand {
  private final String orderId;
  private final String paymentKey;
  private final String cancelReason;
  private final String provider;
  private final BigDecimal cancelAmount;
  private final Long taxFreeAmount;
  private final String idempotencyKey;

  @Builder
  public RefundOrderProviderCommand(
      String orderId, String paymentKey, String cancelReason, String provider,
      BigDecimal cancelAmount, Long taxFreeAmount, String idempotencyKey) {
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    ValidationAssert.requireNonBlank("cancelReason", cancelReason);
    PaymentAssert.requireProvider("provider", provider);

    PaymentAssert.requireProductPrice("cancelAmount", cancelAmount);
    if (taxFreeAmount != null)
      PaymentAssert.requireNonNegativeAmount("taxFreeAmount", taxFreeAmount);
    if (idempotencyKey != null)
      ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);

    this.orderId = orderId;
    this.paymentKey = paymentKey;
    this.cancelReason = cancelReason;
    this.provider = provider;
    this.cancelAmount = cancelAmount;
    this.taxFreeAmount = taxFreeAmount;
    this.idempotencyKey = idempotencyKey;
  }

  public static RefundOrderProviderCommand from(RefundPaymentCommand command){
    return RefundOrderProviderCommand.builder()
        .orderId(command.getOrderId())
        .paymentKey(command.getPaymentKeyId())
        .cancelReason(command.getCancelReason())
        .provider(command.getProvider())
        .cancelAmount(command.getCancelAmount() == null ? null : BigDecimal.valueOf(command.getCancelAmount()))
        .taxFreeAmount(command.getTaxFreeAmount())
        .idempotencyKey(command.getIdempotencyKey())
        .build();
  }
}
