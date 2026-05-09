package com.memecommerce.payment.port.usecase.response.mapper;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;

public final class PaymentResponseValueMapper {
  private PaymentResponseValueMapper() {}

  public static String instant(Instant value) {
    return value == null ? null : value.toString();
  }

  public static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }

  public static String enumCode(Enum<?> value) {
    if (value == null) return null;
    try {
      Method getCode = value.getClass().getMethod("getCode");
      Object code = getCode.invoke(value);
      return code == null ? null : code.toString();
    } catch (ReflectiveOperationException ignored) {
      return value.name();
    }
  }
}
