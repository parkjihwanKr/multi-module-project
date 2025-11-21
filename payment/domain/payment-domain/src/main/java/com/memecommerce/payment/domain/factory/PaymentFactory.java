package com.memecommerce.payment.domain.factory;

import java.time.Clock;
import java.util.Objects;

public class PaymentFactory {
  private final Clock clock;

  public PaymentFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }

}
