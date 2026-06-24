package com.memecommerce.payment.domain.support;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Locale;

public final class PaymentAssert {

  private static final BigDecimal MAX_PRODUCT_PRICE = new BigDecimal("10000000");
  private static final BigDecimal MAX_TOTAL_PRICE = new BigDecimal("100000000");
  private static final long MAX_PRODUCT_QTY = 999L;
  private static final long MAX_PAYMENT_AMOUNT = 100000000L;

  private PaymentAssert() {}

  public static String requireCurrency(String fieldName, String currency) {
    String normalized = requireRequiredString(fieldName, currency).toUpperCase(Locale.ROOT);

    if (!"KRW".equals(normalized)) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS, fieldName + "는(은) KRW만 허용됩니다.");
    }

    return normalized;
  }

  public static String requireProvider(String fieldName, String provider) {
    String normalized = requireRequiredString(fieldName, provider).toUpperCase(Locale.ROOT);

    PaymentProvider paymentProvider = PaymentProvider.parsePaymentProvider(normalized);
    if (paymentProvider == null) {
      throw new PaymentCustomException(
          PaymentExceptionCode.NOT_EXIST_PROVIDER,
          "invalid payment provider: " + provider);
    }

    return paymentProvider.getCode();
  }

  public static BigDecimal requireProductPrice(String fieldName, BigDecimal productPrice) {
    requireRequired(fieldName, productPrice);
    if (productPrice.signum() <= 0 || productPrice.compareTo(MAX_PRODUCT_PRICE) > 0) {
      throw new PaymentCustomException(
          PaymentExceptionCode.PRICE_IS_POSITIVE,
          fieldName + " must be between 1 and " + MAX_PRODUCT_PRICE);
    }
    return productPrice;
  }

  public static Long requireProductQty(String fieldName, Long productQty) {
    requireRequired(fieldName, productQty);
    if (productQty <= 0L || productQty > MAX_PRODUCT_QTY) {
      throw new PaymentCustomException(
          PaymentExceptionCode.QTY_IS_POSITIVE,
          fieldName + " must be between 1 and " + MAX_PRODUCT_QTY);
    }
    return productQty;
  }

  public static BigDecimal requireTotalPrice(String fieldName, BigDecimal totalPrice) {
    requireRequired(fieldName, totalPrice);
    if (totalPrice.signum() <= 0 || totalPrice.compareTo(MAX_TOTAL_PRICE) > 0) {
      throw new PaymentCustomException(
          PaymentExceptionCode.PRICE_IS_POSITIVE,
          fieldName + " must be between 1 and " + MAX_TOTAL_PRICE);
    }
    return totalPrice;
  }

  public static Long requirePositiveAmount(String fieldName, Long amount) {
    requireRequired(fieldName, amount);
    if (amount <= 0L || amount > MAX_PAYMENT_AMOUNT) {
      throw new PaymentCustomException(
          PaymentExceptionCode.PRICE_IS_POSITIVE,
          fieldName + " must be between 1 and " + MAX_PAYMENT_AMOUNT);
    }
    return amount;
  }

  public static Long requireNonNegativeAmount(String fieldName, Long amount) {
    requireRequired(fieldName, amount);
    if (amount < 0L || amount > MAX_PAYMENT_AMOUNT) {
      throw new PaymentCustomException(
          PaymentExceptionCode.PRICE_IS_POSITIVE,
          fieldName + " must be between 0 and " + MAX_PAYMENT_AMOUNT);
    }
    return amount;
  }

  public static BigDecimal requireNonNegativeAmount(String fieldName, BigDecimal amount) {
    requireRequired(fieldName, amount);
    if (amount.signum() < 0 || amount.compareTo(MAX_TOTAL_PRICE) > 0) {
      throw new PaymentCustomException(
          PaymentExceptionCode.PRICE_IS_POSITIVE,
          fieldName + " must be between 0 and " + MAX_TOTAL_PRICE);
    }
    return amount;
  }

  public static Long requirePositiveQuantity(String fieldName, Long quantity) {
    return requireProductQty(fieldName, quantity);
  }

  public static long requirePositiveQuantity(String fieldName, long quantity) {
    if (quantity <= 0L || quantity > MAX_PRODUCT_QTY) {
      throw new PaymentCustomException(
          PaymentExceptionCode.QTY_IS_POSITIVE,
          fieldName + " must be between 1 and " + MAX_PRODUCT_QTY);
    }
    return quantity;
  }

  public static void requireTotalAmount(
      String fieldName,
      BigDecimal productPrice,
      Long productQty,
      BigDecimal totalPrice) {

    requireProductPrice("productPrice", productPrice);
    requireProductQty("productQty", productQty);
    requireTotalPrice(fieldName, totalPrice);

    BigDecimal expected = productPrice.multiply(BigDecimal.valueOf(productQty));

    if (expected.compareTo(totalPrice) != 0) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          fieldName + "는(은) productPrice * productQty와 같아야 합니다.");
    }
  }

  public static <T extends Collection<?>> T requireNonEmpty(String fieldName, T value) {
    requireRequired(fieldName, value);
    if (value.isEmpty()) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_EXIST_EVENT);
    }
    return value;
  }

  public static void requireAmountEquals(String message, BigDecimal expected, BigDecimal actual) {
    DomainAssert.requireNonNull("expected", expected);
    DomainAssert.requireNonNull("actual", actual);

    if (expected.compareTo(actual) != 0)
      throw new PaymentCustomException(PaymentExceptionCode.PRICE_IS_POSITIVE);
    // DomainAssert.requireTrue(expected.compareTo(actual) == 0, message);
  }

  private static String requireRequiredString(String fieldName, String value) {
    requireRequired(fieldName, value);
    String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          fieldName);
    }
    return trimmed;
  }

  private static <T> T requireRequired(String fieldName, T value) {
    if (value == null) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          fieldName);
    }
    return value;
  }
}
