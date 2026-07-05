package com.memecommerce.promotion.infra.ddb.outbox;

import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import java.util.Locale;
import java.util.Set;
import lombok.Getter;

public enum PromotionOutboxType {
  TYPE_PROMOTION_PREPARE("PROMOTION_PREPARE"),
  TYPE_PAYMENT_CONFIRMED("PROMOTION_PAYMENT_CONFIRMED"),
  ;

  @Getter
  private final String code;

  PromotionOutboxType(String code){
    this.code = code;
  }

  public static PromotionOutboxType from(String v) {
    if (v == null) return TYPE_PROMOTION_PREPARE;
    String s = v.trim().toUpperCase(Locale.ROOT);

    for (PromotionOutboxType st : values()) {
      if (st.code.equals(s) || st.name().equals(s)) return st;
    }

    return TYPE_PROMOTION_PREPARE;
  }
  
  public static PromotionOutboxType fromCode(String code){
    Set<PromotionOutboxType> typeSet = Set.of(
        TYPE_PROMOTION_PREPARE,
        TYPE_PAYMENT_CONFIRMED);
    for (PromotionOutboxType type : typeSet)
      if (type.getCode().equals(code) || type.name().equals(code))
        return type;
    throw new PromotionCustomException(PromotionExceptionCode.NOT_EXIST_TYPE);
  }
}
