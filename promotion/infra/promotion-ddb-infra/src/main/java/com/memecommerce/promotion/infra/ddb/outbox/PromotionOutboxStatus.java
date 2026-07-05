package com.memecommerce.promotion.infra.ddb.outbox;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.util.Locale;
import java.util.Set;
import lombok.Getter;

public enum PromotionOutboxStatus {
  PENDING("PENDING"),
  PUBLISHED("PUBLISHED"),
  PROCESSING("PROCESSING"),
  REFUNDING("REFUNDING"),
  REFUNDED("REFUNDED"),
  DONE("DONE"),
  FAILED("FAILED");

  @Getter
  private final String code;

  PromotionOutboxStatus(String code){
    this.code = code;
  }

  public static PromotionOutboxStatus from(String v) {
    if (v == null) return PENDING;
    String s = v.trim().toUpperCase(Locale.ROOT);

    for (PromotionOutboxStatus st : values()) {
      if (st.code.equals(s)) return st;
    }

    if ("PENDING".equals(s)) return PENDING;
    if ("PUBLISHED".equals(s)) return PUBLISHED;
    if ("PROCESSING".equals(s)) return PROCESSING;
    if ("DONE".equals(s)) return DONE;
    if ("FAILED".equals(s)) return FAILED;

    return PENDING;
  }

  public static PromotionOutboxStatus fromCode(String code){
    Set<PromotionOutboxStatus> statusSet = Set.of(PENDING, PUBLISHED, PROCESSING, DONE, FAILED);
    for (PromotionOutboxStatus status : statusSet)
      if (status.getCode().equals(code))
        return status;
    throw new PromotionCustomException(PromotionExceptionCode.NOT_EXIST_STATUS);
  }
}
