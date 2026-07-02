package com.memecommerce.order.port.usecase.support;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

public final class OrderPortUseCaseSupport {
  private OrderPortUseCaseSupport() {}

  public static String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }

  public static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }
}
