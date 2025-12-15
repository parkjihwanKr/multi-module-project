package com.memecommerce.order.domain.entity; // 프로젝트 패키지에 맞춰 조정

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;
import java.util.Set;

public enum OrderStatus {
  PREPARE("PREPARE"),                 // 주문 init
  PAYMENT_PENDING("PAYMENT_PENDING"), // 결제 대기
  PAID("PAID"),                       // 결제 성공(정산 대기) -> 결제만 성공한 상황
  CONFIRMED("CONFIRMED"),             // 재고 확정/주문 확정
  REJECTED("REJECTED"),               // 결제 실패/재고 부족 등으로 거절
  CANCELLED("CANCELLED"),             // 사용자가 취소
  REFUNDED("REFUNDED"),               // 환불 완료
  FULFILLED("FULFILLED");             // 배송/이행 완료

  private final String code;
  OrderStatus(String code) { this.code = code; }

  @JsonValue
  public String getCode() { return code; }

  @JsonCreator
  public static OrderStatus from(String v) {
    if (v == null) return PAYMENT_PENDING;
    String s = v.trim().toUpperCase(Locale.ROOT);
    for (OrderStatus st : values()) {
      if (st.code.equals(s)) return st;
    }
    // 과거 데이터 호환(예: ORDER_SUCCEED → CONFIRMED)
    if ("ORDER_SUCCEED".equals(s)) return CONFIRMED;
    if ("ORDER_REJECTED".equals(s)) return REJECTED;
    if ("PAYMENT_PENDING".equals(s)) return PAYMENT_PENDING;
    return PAYMENT_PENDING;
  }

  public boolean canTransitTo(OrderStatus target) {
    return switch (this) {
      case PREPARE
          -> target == PREPARE;
      case PAYMENT_PENDING
          -> target == PAID || target == REJECTED || target == CANCELLED;
      case PAID
          -> target == CONFIRMED || target == REFUNDED || target == CANCELLED;
      case CONFIRMED
          -> target == FULFILLED || target == REFUNDED;
      case REJECTED -> false;
      case CANCELLED -> false;
      case REFUNDED -> false;
      case FULFILLED -> false;
    };
  }

  public static boolean contain(OrderStatus requestStatus){
    Set<OrderStatus> orderStatusSet = Set.of(
        OrderStatus.PAID, OrderStatus.CANCELLED, OrderStatus.PAYMENT_PENDING,
        OrderStatus.FULFILLED, OrderStatus.CONFIRMED, OrderStatus.REFUNDED,
        OrderStatus.REJECTED);
    for(OrderStatus status : orderStatusSet){
      if(status.equals(requestStatus)) return true;
    }
    return false;
  }

  public static boolean isPrepare(OrderStatus requestStatus){
   return OrderStatus.PREPARE.equals(requestStatus);
  }

  public static boolean isAllowedPaid(OrderStatus requestStatus){
    Set<OrderStatus> allowPaidStatusSet = Set.of(
        OrderStatus.PREPARE, OrderStatus.PAYMENT_PENDING);
    for(OrderStatus status : allowPaidStatusSet){
      if(status.equals(requestStatus)) return true;
    }
    return false;
  }

  public static boolean isCompleted(OrderStatus requestStatus){
    Set<OrderStatus> allowPaidStatusSet = Set.of(
        OrderStatus.REJECTED, OrderStatus.CANCELLED,
        OrderStatus.FULFILLED, OrderStatus.CONFIRMED);
    for(OrderStatus status : allowPaidStatusSet)
      if(status.equals(requestStatus)) return true;
    return false;
  }

  public static boolean isAllowedCancelled(OrderStatus requestStatus){
    Set<OrderStatus> allowPaidStatusSet = Set.of(
        OrderStatus.CANCELLED);
    for(OrderStatus status : allowPaidStatusSet){
      if(status.equals(requestStatus)) return true;
    }
    return false;
  }

  public static boolean isAllowedConfirm(OrderStatus requestStatus){
    Set<OrderStatus> allowConfirmStatusSet = Set.of(OrderStatus.PAID);
    for(OrderStatus status : allowConfirmStatusSet){
      if(status.equals(requestStatus)) return true;
    }
    return false;
  }
}
