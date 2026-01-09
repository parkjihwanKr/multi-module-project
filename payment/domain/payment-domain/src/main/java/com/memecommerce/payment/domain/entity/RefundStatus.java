package com.memecommerce.payment.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum RefundStatus {
  NONE("NONE"),               // 환불 대상 아님/요청 없음
  REQUESTED("REQUESTED"),     // 환불 요청 접수(취소 버튼 누름/정책 승인 등)
  PROCESSING("PROCESSING"),   // PG 환불 호출 진행중(락 역할)
  SUCCEEDED("SUCCEEDED"),     // 환불 완료
  FAILED("FAILED");           // 환불 실패(재시도/CS介入)

  private final String code;
  RefundStatus(String code) { this.code = code; }

  @JsonValue
  public String getCode() { return code; }

  @JsonCreator
  public static RefundStatus from(String v) {
    if (v == null) return NONE;
    String s = v.trim().toUpperCase(Locale.ROOT);
    for (RefundStatus st : values()) {
      if (st.code.equals(s)) return st;
    }
    // 과거/별칭 대응
    if ("PENDING".equals(s)) return REQUESTED;
    if ("SUCCESS".equals(s)) return SUCCEEDED;
    return NONE;
  }

  public boolean isTerminal() {
    return this == SUCCEEDED || this == FAILED;
  }
}

