package com.memecommerce.order.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public enum OrderStatus {
  // 정상 처리 상태
  PREPARE("PREPARE"),
  PAYMENT_PENDING("PAYMENT_PENDING"),
  PAYMENT_CONFIRMING("PAYMENT_CONFIRMING"),
  PAID("PAID"),
  FULFILLMENT_REQUESTED("FULFILLMENT_REQUESTED"),
  SHIPPING("SHIPPING"),
  // 구매 완료
  COMPLETED("COMPLETED"),
  // 구매 확정
  CONFIRMED("CONFIRMED"),

  // 실패 상태
  REJECTED("REJECTED"),

  // 취소 상태
  CANCELLED("CANCELLED"),
  REFUNDING("REFUNDING"),
  REFUNDED("REFUNDED"),
  ;
  private final String code;

  OrderStatus(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static OrderStatus from(String v) {
    if (v == null) return PAYMENT_PENDING;
    String s = v.trim().toUpperCase(Locale.ROOT);

    for (OrderStatus st : values()) {
      if (st.code.equals(s)) return st;
    }

    if ("ORDER_SUCCEED".equals(s)) return PAID;
    if ("ORDER_REJECTED".equals(s)) return REJECTED;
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
    return this == CONFIRMED || this == CANCELLED || this == REJECTED || this == REFUNDED;
  }

  public boolean canTransitTo(OrderStatus target) {
    if (target == null) return false;
    if (this == target) return true;

    return switch (this) {
      case PAYMENT_CONFIRMING -> target == PAID || target == CANCELLED;
      case PREPARE, PAYMENT_PENDING ->
          target == PAYMENT_CONFIRMING
              || target == PAID
              || target == CANCELLED
              || target == REJECTED;

      case PAID -> target == FULFILLMENT_REQUESTED || target == CANCELLED || target == REFUNDED;

      case FULFILLMENT_REQUESTED -> target == SHIPPING || target == CANCELLED || target == REFUNDED;

      case SHIPPING -> target == COMPLETED || target == CANCELLED || target == REFUNDED;

      case COMPLETED -> target == REFUNDED || target == CONFIRMED;

      case REJECTED, CANCELLED, REFUNDED, REFUNDING, CONFIRMED -> false;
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

  public static boolean isDeletedStatus(OrderStatus currentStatus) {
    Set<OrderStatus> allowDeletedStatus =
        Set.of(
            OrderStatus.CONFIRMED,
            OrderStatus.REJECTED,
            OrderStatus.CANCELLED,
            OrderStatus.REFUNDED);
    for (OrderStatus orderStatus : allowDeletedStatus) {
      if (orderStatus.equals(currentStatus)) return true;
    }
    return false;
  }

  public static boolean isUncompleted(OrderStatus status) {
    Set<OrderStatus> uncompeletedStatusSet = Set.of(OrderStatus.PREPARE, OrderStatus.SHIPPING);
    for (OrderStatus orderStatus : uncompeletedStatusSet) {
      if (orderStatus.equals(status)) return true;
    }
    return false;
  }

  public static boolean isAllowedRefundStatus(String status) {
    return PAID.getCode().equals(status);
  }

  public static boolean isRefundingStatus(OrderStatus status) {
    return REFUNDING.equals(status);
  }

  public static boolean isTransitToSoftDeleteOrRestore(OrderStatus status) {
    Set<OrderStatus> cannotTransitToResultSet =
        Set.of(PREPARE, PAYMENT_PENDING, PAYMENT_CONFIRMING, PAID, SHIPPING, COMPLETED, REFUNDING);
    for (OrderStatus orderStatus : cannotTransitToResultSet)
      if (orderStatus.equals(status)) return false;
    return true;
  }
}
