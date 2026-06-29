package com.memecommerce.payment.contract.usecase.support;

import java.math.BigDecimal;
import java.time.Instant;

public class PaymentRequestSupport {
  private PaymentRequestSupport() {}

  public static void allowCurrency(String currency) {
    if (!"KRW".equals(currency)) {
      throw new IllegalArgumentException("Unsupported currency: " + currency);
    }
  }

  public static Instant parse(String at) {
    return Instant.parse(at);
  }

  public static BigDecimal bigDecimal(String price) {
    final BigDecimal parsedPrice;
    try {
      parsedPrice = new BigDecimal(price);
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException("price는 유효한 숫자 형식이어야 합니다.", exception);
    }
    return parsedPrice;
  }
}
