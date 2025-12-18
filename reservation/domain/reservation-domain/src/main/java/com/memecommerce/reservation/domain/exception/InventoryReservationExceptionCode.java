package com.memecommerce.reservation.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum InventoryReservationExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "RESERVATION-001",
      "해당 상품 재고 예약을 찾을 수 없습니다."),
  ALREADY_FINALIZED(
      HttpStatusCode.NOT_FOUND, "RESERVATION-002",
      "해당 재고 예약은 마감되었습니다."),
  ALREADY_HELD_DIFFERENT_IDEMPOTENCY_KEY(
      HttpStatusCode.NOT_FOUND, "RESERVATION-003",
      "다른 멱등성 키로 예약을 하였습니다."),
  NOT_HELD_STATUS(
      HttpStatusCode.NOT_FOUND, "RESERVATION-004",
      "해당 상품 재고 예약 상태가 아닙니다."),
  EXPIRED(
      HttpStatusCode.NOT_FOUND, "RESERVATION-005",
      "해당 상품 재고 예약이 만료된 상태입니다."),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
