package com.memecommerce.order.app.support;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;

public final class OrderPaymentAssert {
  private static final BigDecimal MAX_PRODUCT_PRICE = new BigDecimal("10000000");
  private static final BigDecimal MAX_TOTAL_PRICE = new BigDecimal("100000000");
  private static final long MAX_PRODUCT_QTY = 999L;
  private static final long MAX_PAYMENT_AMOUNT = 100000000L;
  private static final Set<String> SUPPORTED_PROVIDERS = Set.of("TOSS", "KAKAO", "NAVER");
  private static final Set<String> SUPPORTED_CURRENCIES = Set.of("KRW");

  private OrderPaymentAssert() {}

  public static BigDecimal requireProductPrice(String fieldName, BigDecimal price) {
    requireAmountRange(fieldName, price, BigDecimal.ONE, MAX_PRODUCT_PRICE);
    return price;
  }

  public static BigDecimal requireTotalPrice(String fieldName, BigDecimal price) {
    requireAmountRange(fieldName, price, BigDecimal.ONE, MAX_TOTAL_PRICE);
    return price;
  }

  public static Long requireProductQty(String fieldName, Long qty) {
    ValidationAssert.requireNonNull(fieldName, qty);
    ValidationAssert.requireTrue(
        qty > 0L && qty <= MAX_PRODUCT_QTY,
        fieldName + " must be between 1 and " + MAX_PRODUCT_QTY);
    return qty;
  }

  public static Long requirePositiveAmount(String fieldName, Long amount) {
    ValidationAssert.requireNonNull(fieldName, amount);
    ValidationAssert.requireTrue(
        amount > 0L && amount <= MAX_PAYMENT_AMOUNT,
        fieldName + " must be between 1 and " + MAX_PAYMENT_AMOUNT);
    return amount;
  }

  public static String requireProvider(String fieldName, String provider) {
    String normalized = requireNonBlankUpper(fieldName, provider);
    ValidationAssert.requireTrue(
        SUPPORTED_PROVIDERS.contains(normalized),
        "unsupported payment provider: " + provider);
    return normalized;
  }

  public static String requireCurrency(String fieldName, String currency) {
    String normalized = requireNonBlankUpper(fieldName, currency);
    ValidationAssert.requireTrue(
        SUPPORTED_CURRENCIES.contains(normalized),
        "unsupported payment currency: " + currency);
    return normalized;
  }

  private static void requireAmountRange(
      String fieldName,
      BigDecimal value,
      BigDecimal min,
      BigDecimal max) {
    ValidationAssert.requireNonNull(fieldName, value);
    ValidationAssert.requireTrue(
        value.compareTo(min) >= 0 && value.compareTo(max) <= 0,
        fieldName + " must be between " + min + " and " + max);
  }

  private static String requireNonBlankUpper(String fieldName, String value) {
    ValidationAssert.requireNonBlank(fieldName, value);
    return value.trim().toUpperCase(Locale.ROOT);
  }
}
