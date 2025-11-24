package com.memecommerce.payment.domain.factory;

import com.memecommerce.payment.domain.converter.PaymentConfirmSpec;
import com.memecommerce.payment.domain.entity.Payment;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public class PaymentFactory {
  private final Clock clock;

  public PaymentFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

  public Payment from(PaymentConfirmSpec spec){
    return Payment.Builder.builder()
        .id(UUID.randomUUID().toString())
        .productId(spec.getProductId())
        .orderId(spec.getOrderId())
        .build();
  }
}
