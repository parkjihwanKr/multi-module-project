package com.memecommerce.order.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public enum OrderStatus {
  // SUCCESS Status
  PREPARE("PREPARE"),       // 주문 초안(예약 HOLD 등 선행 가능)
  PAYMENT_PENDING("PAYMENT_PENDING"),     // 주문 초안 생성 시, 초기 상태
  // CONFIRM("CONFIRM"),
  PAID("PAID"),             // 결제 검증 완료 + 주문 결제 확정
  SHIPPING("SHIPPING"),     // 배송 시작
  COMPLETED("COMPLETED"),   // 배송 완료/구매 확정

  // FAIL Status
  REJECTED("REJECTED"),     // 결제 실패/재고 문제 등으로 거절(종결)

  // CANCEL Status
  REFUNDING("REFUNDING"),   // PG사의 환불 요청
  CANCELLED("CANCELLED"),   // 사용자/시스템 취소(종결)
  REFUNDED("REFUNDED"),     // 환불 완료(종결)

  ;
  private final String code;

  OrderStatus(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  /**
   * 저장된 문자열 -> enum 복원.
   * - 과거 데이터 호환 유지
   * - 알 수 없는 값은 안전하게 PREPARE로(또는 네 정책에 맞게 바꿔도 됨)
   */
  @JsonCreator
  public static OrderStatus from(String v) {
    if (v == null) return PAYMENT_PENDING;
    String s = v.trim().toUpperCase(Locale.ROOT);

    for (OrderStatus st : values()) {
      if (st.code.equals(s)) return st;
    }

    if ("ORDER_SUCCEED".equals(s)) return PAID;
    if ("ORDER_REJECTED".equals(s)) return REJECTED;
    // if ("PAYMENT_PENDING".equals(s)) return PREPARE;
    if (PREPARE.getCode().equals(s)) return PAYMENT_PENDING;

    return PAYMENT_PENDING;
  }

  public static Optional<OrderStatus> findByCodeOrName(String rawStatus) {
    if (rawStatus == null) return Optional.empty();

    String trimmed = rawStatus.trim();
    if (trimmed.isEmpty()) return Optional.empty();

    for (OrderStatus orderStatus : values()) {
      if (orderStatus.name().equalsIgnoreCase(trimmed)
          || orderStatus.getCode().equalsIgnoreCase(trimmed)) {
        return Optional.of(orderStatus);
      }
    }

    return Optional.empty();
  }

  public boolean isTerminal() {
    return this == COMPLETED || this == CANCELLED || this == REJECTED || this == REFUNDED;
  }

  public boolean canTransitTo(OrderStatus target) {
    if (target == null) return false;
    if (this == target) return true; // 멱등 호출 허용(원하면 false로 바꿔도 됨)

    return switch (this) {
      case PREPARE, PAYMENT_PENDING ->
          target == PAID || target == CANCELLED || target == REJECTED;

      case PAID ->
          target == SHIPPING || target == CANCELLED || target == REFUNDED;

      case SHIPPING ->
          target == COMPLETED || target == CANCELLED || target == REFUNDED;

      case COMPLETED ->
        // 완료 후 환불 허용 여부는 정책에 따라:
          target == REFUNDED;

      case REJECTED, CANCELLED, REFUNDED, REFUNDING ->
          false;
    };
  }

  public static boolean contains(OrderStatus requestStatus) {
    return requestStatus != null;
  }

  public static boolean isPrepare(OrderStatus requestStatus) {
    return PREPARE.equals(requestStatus);
  }

  public static boolean isPaymentPending(OrderStatus requestStatus) {
    return PAYMENT_PENDING.equals(requestStatus);
  }

  public static boolean isAllowedPaid(OrderStatus currentStatus) {
    return currentStatus != null && currentStatus.canTransitTo(PAID);
  }

  /** 취소 가능한가(현재 상태 기준) */
  public static boolean isAllowedCancelled(OrderStatus currentStatus) {
    return currentStatus != null && currentStatus.canTransitTo(CANCELLED);
  }

  public static boolean isAllowedShipping(OrderStatus currentStatus) {
    return currentStatus != null && currentStatus.canTransitTo(SHIPPING);
  }

  public static boolean isAllowedCompleted(OrderStatus currentStatus) {
    return currentStatus != null && currentStatus.canTransitTo(COMPLETED);
  }

  public static boolean isTerminal(OrderStatus status) {
    return status != null && status.isTerminal();
  }

  // softDelete 상태가 될 수 있는지?
  public static boolean isDeletedStatus(OrderStatus currentStatus){
    Set<OrderStatus> allowDeletedStatus = Set.of(
        OrderStatus.REJECTED, OrderStatus.COMPLETED, OrderStatus.REFUNDED);
    for (OrderStatus orderStatus : allowDeletedStatus) {
      if(orderStatus.equals(currentStatus))
        return true;
    }
    return false;
  }

  public static boolean isUncompleted(OrderStatus status){
    Set<OrderStatus> uncompeletedStatusSet = Set.of(
        OrderStatus.PREPARE, OrderStatus.SHIPPING);
    for (OrderStatus orderStatus : uncompeletedStatusSet) {
      if (orderStatus.equals(status))
        return true;
    }
    return false;
  }

  public static boolean isAllowedRefundStatus(String status){
    Set<OrderStatus> uncompeletedStatusSet = Set.of(
        OrderStatus.PAID, OrderStatus.SHIPPING);
    for (OrderStatus orderStatus : uncompeletedStatusSet) {
      if (orderStatus.getCode().equals(status))
        return true;
    }
    return false;
  }

  public static boolean isRefundingStatus(OrderStatus status){
    return REFUNDING.equals(status);
  }

  public static boolean isTransitToSoftDeleteOrRestore(OrderStatus status){
    // PREPARE, PAYMENT_PENDING, PAID, SHIPPING 상태는 softDelete/Restore가 아니라, Cancel을 통해 처리 가능
    // 그러므로, 해당 메서드 안에서는 처리를 할 수 없게 함.
    // 결론 : 아래의 상태는 프로세스 진행 중에 있는 상태이기에 처리 불가능
    Set<OrderStatus> cannotTransitToResultSet
        = Set.of(PREPARE, PAYMENT_PENDING, PAID, SHIPPING, REFUNDING);
    for (OrderStatus orderStatus : cannotTransitToResultSet)
      if (orderStatus.equals(status)) return false;
    return true;
  }
}
