package com.memecommerce.order.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum OrderExceptionCode{

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "ORDER-001", "해당 주문을 찾을 수 없습니다."),
  NOT_MATCH_ORDER_ID(
      HttpStatusCode.BAD_REQUEST, "ORDER-002","저장된 내역과 요청하신 주문 번호가 일치하지 않습니다."),
  NOT_MATCH_ORDER_KEY(
      HttpStatusCode.BAD_REQUEST, "ORDER-003","저장된 내역과 요청하신 주문 키가 일치하지 않습니다.")
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}