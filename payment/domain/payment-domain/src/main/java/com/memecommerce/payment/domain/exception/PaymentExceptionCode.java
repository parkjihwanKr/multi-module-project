package com.memecommerce.payment.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PaymentExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(), "PAYMENT-001",
      "해당 결제를 찾을 수 없습니다."),

  REQUIRED_ENH_DDB(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "PAYMENT-002",
      "EnhancedDynamoDBClient가 연결되지 않았습니다."),

  REQUIRED_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "PAYMENT-003",
      "Payment 테이블 이름이 설정되지 않았습니다."),

  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-004",
      "해당 결제에 누락된 필드가 존재합니다 : "),

  REQUIRED_OBJECT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-005",
      "결제 엔티티는 필수입니다."),

  ALREADY_COMPLETED_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-006",
      "이미 완료된 결제 상태입니다."),

  QTY_IS_POSITIVE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-007",
      "주문 상품 수량은 양수여야 합니다."),

  PRICE_IS_POSITIVE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-008",
      "총 주문 금액은 양수여야 합니다."),

  NOT_EXIST_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-009",
      "존재하지 않는 결제 상태입니다."),

  NOT_EXIST_EVENT_TYPE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-010",
      "존재하지 않는 결제 이벤트 타입입니다."),

  CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(), "PAYMENT-011",
      "결제 처리 중 동시성 충돌이 발생했습니다."),

  NOT_EXIST_PROVIDER(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-012",
      "존재하지 않는 결제 제공자입니다."),

  NOT_EXIST_EVENT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-013",
      "존재하지 않는 결제 Outbox 이벤트입니다."),

  UNSUPPORTED_CURRENCY(
      DomainHttpStatus.FORBIDDEN.getValue(), "PAYMENT-014",
      "아직 지원하지 않는 통화입니다."),

  INVALID_TYPE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-015",
      "결제 타입이 잘못된 요청을 하였습니다."
  ),

  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PAYMENT-016",
      "잘못된 파라미터 요청입니다."),

  ALREADY_PURCHASED_ITEM(
      DomainHttpStatus.CONFLICT.getValue(), "PAYMENT-017",
      "이미 구매한 상품입니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
