package com.memecommerce.order.api.support;

import java.math.BigDecimal;

public final class OrderApiParser {
  private OrderApiParser() {}

  public static BigDecimal requirePositivePrice(String price) {
    if (price == null || price.isBlank()) {
      throw invalidArgument("price???꾩닔?낅땲??");
    }

    return parsePositivePrice(price);
  }

  public static BigDecimal optionalPositivePrice(String price) {
    if (price == null || price.isBlank()) {
      return null;
    }

    return parsePositivePrice(price);
  }

  private static BigDecimal parsePositivePrice(String price) {
    BigDecimal parsed = parsePrice(price);

    if (parsed.compareTo(BigDecimal.ZERO) <= 0) {
      throw invalidArgument("price??0蹂대떎 而ㅼ빞 ?⑸땲??");
    }

    return parsed;
  }

  private static BigDecimal parsePrice(String price) {
    try {
      return new BigDecimal(price.trim());
    } catch (NumberFormatException e) {
      throw invalidArgument("price???レ옄 ?뺤떇?댁뼱???⑸땲??");
    }
  }

  private static IllegalArgumentException invalidArgument(String message) {
    return new IllegalArgumentException(message);
  }
}
