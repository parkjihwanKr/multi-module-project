package com.memecommerce.reservation.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import com.memecommerce.common.domain.DomainHttpStatus;

@Getter
@AllArgsConstructor
public enum InventoryReservationExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(), "INVENTORY-RESERVATION-001",
      "해당 상품 재고 예약을 찾을 수 없습니다."),
  ALREADY_FINALIZED(
      DomainHttpStatus.NOT_FOUND.getValue(), "INVENTORY-RESERVATION-002",
      "해당 재고 예약은 마감되었습니다."),
  ALREADY_HELD_DIFFERENT_IDEMPOTENCY_KEY(
      DomainHttpStatus.NOT_FOUND.getValue(), "INVENTORY-RESERVATION-003",
      "다른 멱등성 키로 예약을 하였습니다."),
  NOT_HELD_STATUS(
      DomainHttpStatus.NOT_FOUND.getValue(), "INVENTORY-RESERVATION-004",
      "해당 상품 재고 예약 상태가 아닙니다."),
  EXPIRED(
      DomainHttpStatus.NOT_FOUND.getValue(), "INVENTORY-RESERVATION-005",
      "해당 상품 재고 예약이 만료된 상태입니다."),
  NOT_EXIST_STATUS(
      DomainHttpStatus.NOT_FOUND.getValue(), "INVENTORY-RESERVATION-006",
      "해당 상품 재고 예약 상태에 존재하지 않는 요청을 하였습니다."),
  NOT_MATCH_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "INVENTORY-RESERVATION-007",
      "일치하지 않는 필드 존재 : "),
  ALREADY_COMPLETED_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "INVENTORY-RESERVATION-008",
      "해당 상품 재고 예약은 이미 완료된 상태입니다."),
  REUSE_FORBIDDEN_NEAR_EXPIRY(
      DomainHttpStatus.BAD_REQUEST.getValue(), "INVENTORY-RESERVATION-009",
      "해당 상품 재고 예약이 얼마 남지 않아, 처리가 불가능합니다. 재요청해주세요."),
  NOT_SUPPORTED_MODE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "INVENTORY-RESERVATION-010",
      "지원되지 않는 주문 예약 모드입니다."),
  TRANS_WRITE_CONFLICT(
      409, "INVENTORY-RESERVATION-011",
      "제고 에약 트랜잭션 쓰기 충돌 오류."),
  RESERVED_QTY_IS_POSITIVE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "INVENTORY-RESERVATION-012",
      "재고 예약 수량은 양수여야합니다."),
  RESERVED_QTY_IS_NOT_EQUAL(
      DomainHttpStatus.BAD_REQUEST.getValue(), "INVENTORY-RESERVATION-013",
      "저장된 재고 예약 수량이 요구하는 예약 수량과 일치하지 않습니다."),
  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "INVENTORY-RESERVATION-014",
      "필수적으로 필요한 필드가 누락되었습니다 : "),
  IDEMPOTENCY_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(), "INVENTORY-RESERVATION-015",
      "멱등성 키 불일치 에러"),
  CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(), "INVENTORY-RESERVATION-016",
      "제고 에약 충돌 오류."),
  ALREADY_EXISTS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "INVENTORY-RESERVATION-017",
      "재고가 이미 존재함"),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
