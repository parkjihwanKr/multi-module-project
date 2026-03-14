package com.memecommerce.payment.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum PaymentStatus {
  PENDING("PENDING"),         // 결제 진행중(승인/웹훅 대기)
  AUTHORIZED("AUTHORIZED"),   // 승인됨(캡처 대기, 사용 시)

  // 이미 완료 시점
  SUCCEEDED("SUCCEEDED"),     // 결제 성공(캡처 완료)
  PG_FAILED("PG_FAILED"),     // 결제사 실패
  FAILED("FAILED"),           // 결제 실패
  CANCELED("CANCELED"),       // 사용/상점 취소
  REFUNDING("REFUNDING"),
  REFUNDED("REFUNDED");       // 환불 완료

  private final String code;
  PaymentStatus(String code) { this.code = code; }

  @JsonValue
  public String getCode() { return code; }

  @JsonCreator
  public static PaymentStatus from(String v) {
    if (v == null) return PENDING;
    String s = v.trim().toUpperCase(Locale.ROOT);

    // 정식 코드 매칭
    for (PaymentStatus st : values()) {
      if (st.code.equals(s)) return st;
    }

    // 과거/별칭 대응
    if ("PAID".equals(s) || "SUCCESS".equals(s) || "SUCCEDED".equals(s)) return SUCCEEDED;
    if ("CANCELLED".equals(s)) return CANCELED;
    if ("AUTH".equals(s) || "AUTHORIZED_PENDING_CAPTURE".equals(s)) return AUTHORIZED;

    return PENDING; // 폴백
  }

  /** 더 이상 상태 전이가 없는 종단 상태인지 */
  public boolean isTerminal() {
    return this == SUCCEEDED || this == FAILED || this == CANCELED || this == REFUNDED;
  }

  /** 유효한 상태 전이인지 검사(서비스 레이어에서 보조적으로 사용) */
  public boolean canTransitTo(PaymentStatus target) {
    return switch (this) {
      case PENDING    -> target == AUTHORIZED || target == SUCCEEDED || target == FAILED || target == CANCELED;
      case AUTHORIZED -> target == SUCCEEDED || target == FAILED || target == CANCELED;
      case SUCCEEDED, FAILED, CANCELED, REFUNDED, PG_FAILED, REFUNDING -> false;
    };
  }

  public static PaymentStatus parsePaymentStatus(String code) {
    if (code == null || code.isBlank()) return null;
    for (PaymentStatus v : PaymentStatus.values()) {
      if (code.equals(v.getCode())) return v;
    }
    try {
      return PaymentStatus.valueOf(code);
    } catch (Exception ignore) {
      return null;
    }
  }
}
