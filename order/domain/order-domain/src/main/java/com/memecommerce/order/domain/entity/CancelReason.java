package com.memecommerce.order.domain.entity;

import java.util.Set;
import lombok.Getter;

@Getter
public enum CancelReason {
  USER_CHANGED_MIND("USER_CHANGED_MIND", "단순 변심"),
  PAYMENT_FAILED("PAYMENT_FAILED", "결제 실패"),
  OUT_OF_STOCK("OUT_OF_STOCK", "재고 부족"),
  SELLER_CANCELLED("SELLER_CANCELLED", "판매자 취소"),
  OTHER("OTHER", "기타");

  private final String code;
  private final String display;

  CancelReason(String code, String display) {
    this.code = code;
    this.display = display;
  }

  public String code() { return code; }
  public String display() { return display; }

  public static CancelReason fromCode(String code) {
    if (code == null || code.isBlank()) return null;
    for (CancelReason r : values()) if (r.code.equals(code)) return r;
    return OTHER; // “모르는 값” 방어 (하위호환)
  }

  public static boolean exist(CancelReason cancelReason){
    Set<CancelReason> reasonSet = Set.of(
        CancelReason.SELLER_CANCELLED, CancelReason.OTHER,
        CancelReason.OUT_OF_STOCK, CancelReason.PAYMENT_FAILED, CancelReason.USER_CHANGED_MIND);
    for (CancelReason cr : reasonSet) {
      if (cr.equals(cancelReason))
        return true;
    }
    return false;
  }
}
