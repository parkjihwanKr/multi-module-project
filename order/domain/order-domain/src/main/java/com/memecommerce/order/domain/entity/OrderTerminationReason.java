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

  public String code() {
    return code;
  }

  public String display() {
    return display;
  }

  public static OrderTerminationReason fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }
    for (OrderTerminationReason reason : values()) {
      if (reason.code.equals(code)) {
        return reason;
      }
    }
    return OTHER;
  }

  public static boolean exist(OrderTerminationReason cancelReason) {
    Set<OrderTerminationReason> reasonSet = Set.of(
        SELLER_CANCELLED,
        OTHER,
        OUT_OF_STOCK,
        PAYMENT_FAILED,
        USER_CHANGED_MIND);
    return reasonSet.contains(cancelReason);
  }
}
