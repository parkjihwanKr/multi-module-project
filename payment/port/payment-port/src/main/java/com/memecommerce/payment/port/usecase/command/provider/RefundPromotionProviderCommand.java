package com.memecommerce.payment.port.usecase.command.provider;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.support.PaymentAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundPromotionProviderCommand {
  private final String promotionId;
  private final String paymentKey;
  private final String cancelReason;
  private final String provider;
  private final BigDecimal cancelAmount;
  private final Long taxFreeAmount;
  private final String idempotencyKey;

  @Builder
  public RefundPromotionProviderCommand(
      String promotionId, String paymentKey, String cancelReason, String provider,
      BigDecimal cancelAmount, Long taxFreeAmount, String idempotencyKey) {
    ValidationAssert.requireNonBlank("promotionId", promotionId);
    ValidationAssert.requireNonBlank("paymentKey", paymentKey);
    ValidationAssert.requireNonBlank("cancelReason", cancelReason);
    PaymentAssert.requireProvider("provider", provider);

    PaymentAssert.requireProductPrice("cancelAmount", cancelAmount);
    if (taxFreeAmount != null)
      PaymentAssert.requireNonNegativeAmount("taxFreeAmount", taxFreeAmount);
    if (idempotencyKey != null)
      ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);

    this.promotionId = promotionId;
    this.paymentKey = paymentKey;
    this.cancelReason = cancelReason;
    this.provider = provider;
    this.cancelAmount = cancelAmount;
    this.taxFreeAmount = taxFreeAmount;
    this.idempotencyKey = idempotencyKey;
  }

  public static RefundPromotionProviderCommand of(
      String promotionId, String paymentKey, String cancelReason, String provider,
      BigDecimal cancelAmount, Long taxFreeAmount, String idempotencyKey){
    return RefundPromotionProviderCommand.builder()
        .promotionId(promotionId)
        .paymentKey(paymentKey)
        .cancelReason(cancelReason)
        .provider(provider)
        .cancelAmount(cancelAmount)
        .taxFreeAmount(taxFreeAmount)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
