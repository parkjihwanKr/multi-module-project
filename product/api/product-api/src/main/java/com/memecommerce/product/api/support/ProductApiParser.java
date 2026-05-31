package com.memecommerce.product.api.support;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.math.BigDecimal;

public final class ProductApiParser {
  private ProductApiParser() {}

  public static BigDecimal requirePositivePrice(String price) {
    if (price == null || price.isBlank())
      throw invalidArgument("price는 필수입니다.");

    return parsePositivePrice(price);
  }

  public static BigDecimal optionalPositivePrice(String price) {
    if (price == null || price.isBlank()) return null;

    return parsePositivePrice(price);
  }

  private static BigDecimal parsePositivePrice(String price) {
    BigDecimal parsed = parsePrice(price);

    if (parsed.compareTo(BigDecimal.ZERO) <= 0)
      throw invalidArgument("price는 0보다 커야 합니다.");

    return parsed;
  }

  private static BigDecimal parsePrice(String price) {
    try {
      return new BigDecimal(price.trim());
    } catch (NumberFormatException e) {
      throw invalidArgument("price는 숫자 형식이어야 합니다.");
    }
  }

  private static ProductCustomException invalidArgument(String message) {
    return new ProductCustomException(
        ProductExceptionCode.INVALID_ARGUMENT, message);
  }
}