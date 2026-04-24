package com.memecommerce.order.infra.outbox;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.util.Locale;
import java.util.Set;
import lombok.Getter;

public enum OrderOutboxStatus {
  PENDING("PENDING"),
  PUBLISHED("PUBLISHED"),
  PROCESSING("PROCESSING"),
  REFUNDING("REFUNDING"),
  REFUNDED("REFUNDED"),
  DONE("DONE"),
  FAILED("FAILED");

  @Getter
  private final String code;

  OrderOutboxStatus(String code){
    this.code = code;
  }

  @JsonCreator
  public static OrderOutboxStatus from(String v) {
    if (v == null) return PENDING;
    String s = v.trim().toUpperCase(Locale.ROOT);

    for (OrderOutboxStatus st : values()) {
      if (st.code.equals(s)) return st;
    }

    if ("PENDING".equals(s)) return PENDING;
    if ("PUBLISHED".equals(s)) return PUBLISHED;
    if ("PROCESSING".equals(s)) return PROCESSING;
    if ("DONE".equals(s)) return DONE;
    if ("FAILED".equals(s)) return FAILED;

    return PENDING;
  }

  public static OrderOutboxStatus fromCode(String code){
    Set<OrderOutboxStatus> statusSet = Set.of(PENDING, PUBLISHED, PROCESSING, DONE, FAILED);
    for (OrderOutboxStatus status : statusSet)
      if (status.getCode().equals(code))
        return status;
    throw new OrderCustomException(OrderExceptionCode.NOT_EXIST_OUTBOX_ORDER_STATUS);
  }
}
