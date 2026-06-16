package com.memecommerce.commerce.catalog.port.usecase.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

public class CommerceCatalogResponseSupport {
  private CommerceCatalogResponseSupport(){}
  static String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }

  static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }
}
