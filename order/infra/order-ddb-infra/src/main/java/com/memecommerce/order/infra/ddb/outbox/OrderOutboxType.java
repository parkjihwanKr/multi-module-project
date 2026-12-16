package com.memecommerce.order.infra.ddb.outbox;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.util.Locale;
import java.util.Set;
import lombok.Getter;

public enum OrderOutboxType {
  TYPE_DEFAULT("ORDER_DEFAULT"),
  TYPE_ORDER_EXPIRE("ORDER_EXPIRE"),
  TYPE_PREPARE_COMPENSATE("ORDER_PREPARE_COMPENSATE"),
  TYPE_CONFIRM_PAYMENT_FAILED("ORDER_CONFIRM_PAYMENT_FAILED"),
  TYPE_REFUND_REQUESTED("ORDER_REFUND_REQUESTED"),
  TYPE_PAYMENT_PENDING("ORDER_PAYMENT_PENDING"),
  TYPE_STATUS_REQUESTED("ORDER_PAYMENT_CONFIRMED"),
  ;

  @Getter private final String code;

  OrderOutboxType(String code) {
    this.code = code;
  }

  @JsonCreator
  public static OrderOutboxType from(String v) {
    if (v == null) return TYPE_PREPARE_COMPENSATE;
    String s = v.trim().toUpperCase(Locale.ROOT);

    for (OrderOutboxType st : values()) {
      if (st.code.equals(s)) return st;
    }

    if ("TYPE_DEFAULT".equals(s)) return TYPE_DEFAULT;
    if ("TYPE_PREPARE_COMPENSATE".equals(s)) return TYPE_PREPARE_COMPENSATE;
    if ("TYPE_CONFIRM_PAYMENT_FAILED".equals(s)) return TYPE_CONFIRM_PAYMENT_FAILED;
    if ("TYPE_REFUND_REQUESTED".equals(s)) return TYPE_REFUND_REQUESTED;
    if ("TYPE_STATUS_REQUESTED".equals(s)) return TYPE_STATUS_REQUESTED;

    return TYPE_PREPARE_COMPENSATE;
  }

  public static OrderOutboxType fromCode(String code) {
    Set<OrderOutboxType> typeSet =
        Set.of(
            TYPE_ORDER_EXPIRE,
            TYPE_PREPARE_COMPENSATE,
            TYPE_CONFIRM_PAYMENT_FAILED,
            TYPE_PAYMENT_PENDING,
            TYPE_STATUS_REQUESTED,
            TYPE_REFUND_REQUESTED);
    for (OrderOutboxType type : typeSet)
      if (type.getCode().equals(code) || type.name().equals(code)) return type;
    throw new OrderCustomException(OrderExceptionCode.NOT_EXIST_OUTBOX_ORDER_TYPE);
  }
}
