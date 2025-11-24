package com.memecommerce.payment.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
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

//  /** 더 이상 상태 전이가 없는 종단 상태인지 */
//  public boolean isTerminal() {
//    return this == SUCCEEDED || this == FAILED || this == CANCELED || this == REFUNDED;
//  }
//
//  /** 유효한 상태 전이인지 검사(서비스 레이어에서 보조적으로 사용) */
//  public boolean canTransitTo(PaymentProvider target) {
//    return switch (this) {
//      case PENDING    -> target == AUTHORIZED || target == SUCCEEDED || target == FAILED || target == CANCELED;
//      case AUTHORIZED -> target == SUCCEEDED || target == FAILED || target == CANCELED;
//      case SUCCEEDED, FAILED, CANCELED, REFUNDED -> false;
//    };
//  }
}
