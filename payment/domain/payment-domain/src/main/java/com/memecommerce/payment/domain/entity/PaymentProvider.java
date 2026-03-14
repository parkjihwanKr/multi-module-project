package com.memecommerce.payment.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import java.util.Locale;

public enum PaymentProvider {
  TOSS("TOSS"),
  KAKAO("KAKAO"),
  NAVER("NAVER")
  ,;

  private final String code;
  PaymentProvider(String code) { this.code = code; }

  @JsonValue
  public String getCode() { return code; }

  @JsonCreator
  public static PaymentProvider from(String v) {
    if (v == null) return TOSS;
    String s = v.trim().toUpperCase(Locale.ROOT);

    // 정식 코드 매칭
    for (PaymentProvider st : values()) {
      if (st.code.equals(s)) return st;
    }

    // 과거/별칭 대응
    //    if ("PAID".equals(s) || "SUCCESS".equals(s) || "SUCCEDED".equals(s)) return SUCCEEDED;
    //    if ("CANCELLED".equals(s)) return CANCELED;
    //    if ("AUTH".equals(s) || "AUTHORIZED_PENDING_CAPTURE".equals(s)) return AUTHORIZED;

    return TOSS; // 폴백
  }

  public static PaymentProvider parsePaymentProvider(String code) {
    if (code == null || code.isBlank()) return null;
    for (PaymentProvider v : PaymentProvider.values()) {
      try {
        if (code.equals(v.getCode())) return v;
      } catch (Exception ignore) {
        throw new PaymentCustomException(PaymentExceptionCode.NOT_EXIST_PROVIDER);
      }
      if (code.equals(v.name())) return v;
    }
    return null;
  }
}
