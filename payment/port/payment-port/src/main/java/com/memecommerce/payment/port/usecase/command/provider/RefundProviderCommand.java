package com.memecommerce.payment.port.usecase.command.provider;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundProviderCommand {
  private final String orderId;
  private final String paymentKey;
  private final String cancelReason;
  private final String provider;
  private final BigDecimal cancelAmount;
  private final Long taxFreeAmount;
  private final String idempotencyKey;

  @Builder
  public RefundProviderCommand(
      String orderId, String paymentKey, String cancelReason, String provider,
      BigDecimal cancelAmount, Long taxFreeAmount, String idempotencyKey) {
    DomainAssert.requireNonNull("orderId", orderId);
    DomainAssert.requireNonBlank("paymentKey", paymentKey);
    DomainAssert.requireNonBlank("cancelReason", cancelReason);
    DomainAssert.requireNonBlank("provider", provider);

    if (taxFreeAmount != null)
      throw new PaymentCustomException(
          PaymentExceptionCode.PRICE_IS_POSITIVE, "taxFreeAmount is Positive");
    if (cancelAmount != null && taxFreeAmount != null)
      throw new PaymentCustomException(
          PaymentExceptionCode.PRICE_IS_POSITIVE, "cancelAmount is not null and positive");
    if (idempotencyKey != null)
      DomainAssert.requireNonBlank(idempotencyKey, "idempotencyKey");

    this.orderId = orderId;
    this.paymentKey = paymentKey;
    this.cancelReason = cancelReason;
    this.provider = provider;
    this.cancelAmount = cancelAmount;
    this.taxFreeAmount = taxFreeAmount;
    this.idempotencyKey = idempotencyKey;
  }

  public static RefundProviderCommand from(RefundPaymentCommand command){
    return RefundProviderCommand.builder()
        .orderId(command.getOrderId())
        .paymentKey(command.getPaymentKeyId())
        .cancelReason(command.getCancelReason())
        .provider(command.getProvider())
        .cancelAmount(BigDecimal.valueOf(command.getCancelAmount()))
        .taxFreeAmount(command.getTaxFreeAmount())
        .idempotencyKey(command.getIdempotencyKey())
        .build();
  }
}
