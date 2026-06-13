package com.memecommerce.payment.port.usecase.support;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import java.math.BigDecimal;
import java.time.Instant;

public class PaymentRequestSupport {
  private PaymentRequestSupport(){}

  public static void allowCurrency(String currency){
    if (!"KRW".equals(currency)) {
      throw new PaymentCustomException(PaymentExceptionCode.UNSUPPORTED_CURRENCY);
    }
  }

  public static Instant parse(String at){
    return Instant.parse(at);
  }

  public static BigDecimal bigDecimal(String price){
    final BigDecimal parsedPrice;
    try {
      parsedPrice = new BigDecimal(price);
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException("price는 유효한 숫자 형식이어야 합니다.", exception);
    }
    return parsedPrice;
  }

}
