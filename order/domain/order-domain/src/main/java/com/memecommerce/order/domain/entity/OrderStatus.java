package com.memecommerce.order.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public enum OrderStatus {
  // SUCCESS Status
  PREPARE("PREPARE"),       // 二쇰Ц 珥덉븞(?덉빟 HOLD ???좏뻾 媛??
  PAYMENT_PENDING("PAYMENT_PENDING"),     // 二쇰Ц 珥덉븞 ?앹꽦 ?? 珥덇린 ?곹깭
  // CONFIRM("CONFIRM"),
  PAID("PAID"),             // 寃곗젣 寃利??꾨즺 + 二쇰Ц 寃곗젣 ?뺤젙
  SHIPPING("SHIPPING"),     // 諛곗넚 ?쒖옉
  COMPLETED("COMPLETED"),   // 諛곗넚 ?꾨즺/援щℓ ?뺤젙

  // FAIL Status
  REJECTED("REJECTED"),     // 寃곗젣 ?ㅽ뙣/?ш퀬 臾몄젣 ?깆쑝濡?嫄곗젅(醫낃껐)

  // CANCEL Status
  REFUNDING("REFUNDING"),   // PG?ъ쓽 ?섎텋 ?붿껌
  CANCELLED("CANCELLED"),   // ?ъ슜???쒖뒪??痍⑥냼(醫낃껐)
  REFUNDED("REFUNDED"),     // ?섎텋 ?꾨즺(醫낃껐)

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
   * ??λ맂 臾몄옄??-> enum 蹂듭썝.
   * - 怨쇨굅 ?곗씠???명솚 ?좎?
   * - ?????녿뒗 媛믪? ?덉쟾?섍쾶 PREPARE濡??먮뒗 ???뺤콉??留욊쾶 諛붽퓭????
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
    if (this == target) return true; // 硫깅벑 ?몄텧 ?덉슜(?먰븯硫?false濡?諛붽퓭????

    return switch (this) {
      case PREPARE, PAYMENT_PENDING ->
          target == PAID || target == CANCELLED || target == REJECTED;

      case PAID ->
          target == SHIPPING || target == CANCELLED || target == REFUNDED;

      case SHIPPING ->
          target == COMPLETED || target == CANCELLED || target == REFUNDED;

      case COMPLETED ->
        // ?꾨즺 ???섎텋 ?덉슜 ?щ????뺤콉???곕씪:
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

  /** 痍⑥냼 媛?ν븳媛(?꾩옱 ?곹깭 湲곗?) */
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

  // softDelete ?곹깭媛 ?????덈뒗吏?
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
    // PREPARE, PAYMENT_PENDING, PAID, SHIPPING ?곹깭??softDelete/Restore媛 ?꾨땲?? Cancel???듯빐 泥섎━ 媛??
    // 洹몃윭誘濡? ?대떦 硫붿꽌???덉뿉?쒕뒗 泥섎━瑜??????녾쾶 ??
    // 寃곕줎 : ?꾨옒???곹깭???꾨줈?몄뒪 吏꾪뻾 以묒뿉 ?덈뒗 ?곹깭?닿린??泥섎━ 遺덇???
    Set<OrderStatus> cannotTransitToResultSet
        = Set.of(PREPARE, PAYMENT_PENDING, PAID, SHIPPING, REFUNDING);
    for (OrderStatus orderStatus : cannotTransitToResultSet)
      if (orderStatus.equals(status)) return false;
    return true;
  }
}
