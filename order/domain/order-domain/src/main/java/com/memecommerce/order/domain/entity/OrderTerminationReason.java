package com.memecommerce.order.domain.entity;

import java.util.Set;
import lombok.Getter;

@Getter
public enum OrderTerminationReason {
  USER_CHANGED_MIND("USER_CHANGED_MIND", "단순 변심"),
  PAYMENT_FAILED("PAYMENT_FAILED", "결제 실패"),
  OUT_OF_STOCK("OUT_OF_STOCK", "재고 부족"),
  SELLER_CANCELLED("SELLER_CANCELLED", "판매자 취소"),
  OTHER("OTHER", "기타");

  private final String code;
  private final String display;

  OrderTerminationReason(String code, String display) {
    this.code = code;
    this.display = display;
  }

  public String code() { return code; }
  public String display() { return display; }

  public static OrderTerminationReason fromCode(String code) {
    if (code == null || code.isBlank()) return null;
    for (OrderTerminationReason r : values()) if (r.code.equals(code)) return r;
    return OTHER; // “모르는 값” 방어 (하위호환)
  }

  public static boolean exist(OrderTerminationReason cancelReason){
    Set<OrderTerminationReason> reasonSet = Set.of(
        OrderTerminationReason.SELLER_CANCELLED, OrderTerminationReason.OTHER,
        OrderTerminationReason.OUT_OF_STOCK, OrderTerminationReason.PAYMENT_FAILED, OrderTerminationReason.USER_CHANGED_MIND);
    for (OrderTerminationReason cr : reasonSet) {
      if (cr.equals(cancelReason))
        return true;
    }
    return false;
  }
}
