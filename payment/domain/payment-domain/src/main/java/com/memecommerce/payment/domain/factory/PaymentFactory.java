package com.memecommerce.payment.domain.factory;

import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.port.ProviderConfirmResult;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

public class PaymentFactory {
  private final Clock clock;

  public PaymentFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

  public Payment from(PaymentConfirmSpec spec, ProviderConfirmResult result){
    if(!spec.getPaymentKey().equals(result.getProviderPaymentKey()))
      throw new IllegalArgumentException("paymentKey 불일치");

    Instant approvedAt = null;
    if (result.getApprovedAt() != null && !result.getApprovedAt().isBlank())
      approvedAt = OffsetDateTime.parse(result.getApprovedAt()).toInstant();

    return Payment.Builder.builder()
        .id(UUID.randomUUID().toString())
        .productId(spec.getProductId())
        .orderId(spec.getOrderId())
        .receiptUrl(result.getRawReceipt())
        .approvedAt(approvedAt)
        .currency(spec.getCurrency())
        .paymentIntentId(spec.getIdempotencyKey())
        //.totalPrice(spec.getTotalPrice())
        .productQuantity(spec.getProductQuantity())
        .provider(PaymentProvider.from(result.getProvider()))
        .createdAt(Instant.now(clock))
        .updatedAt(Instant.now(clock))
        .build();
  }
}
