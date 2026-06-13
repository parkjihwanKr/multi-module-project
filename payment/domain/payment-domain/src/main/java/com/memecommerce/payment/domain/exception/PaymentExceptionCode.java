package com.memecommerce.payment.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum PaymentExceptionCode {
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "PAYMENT-001",
      "해당 결제를 찾을 수 없습니다."),
  REQUIRED_ENH_DDB(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "PAYMENT-002",
      "EnhancedDynamoDBClient 미연결 에러입니다."),
  REQUIRED_TABLE(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "PAYMENT-003",
      "Payment 테이블 이름과 현재 연결이 되지 않았습니다."),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST, "PAYMENT-004",
      "해당 결제에 누락된 필드가 존재합니다 : "),
  REQUIRED_OBJECT(
      HttpStatusCode.BAD_REQUEST, "PAYMENT-005",
      "결제 엔티티는 필수입니다."),
  ALREADY_COMPLETED_STATUS(
      HttpStatusCode.BAD_REQUEST, "PAYMENT-006",
      "이미 완료된 결제 상태입니다."),
  QTY_IS_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "PAYMENT-007",
      "주문하실 상품의 수량은 양수여야합니다."),
  PRICE_IS_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "PAYMENT-008",
      "총 주문하실 상품의 가격은 양수여야합니다."),
  NOT_EXIST_STATUS(
      HttpStatusCode.BAD_REQUEST, "PAYMENT-008",
      "알 수 없는 상태 요청입니다."),
  NOT_EXIST_EVENT_TYPE(
      HttpStatusCode.BAD_REQUEST, "PAYMENT-009",
      "존재하지 않는 이벤트 타입입니다."),
  CONFLICT(
      409, "PAYMENT-010",
      "동시성 이슈"),
  NOT_EXIST_PROVIDER(
      HttpStatusCode.BAD_REQUEST, "PAYMENT-011",
      "존재하지 않는 결제 지원자입니다."),
  NOT_EXIST_EVENT(
      HttpStatusCode.BAD_REQUEST, "PAYMENT-012",
      "존재하지 않는 Outbox Event입니다."),
  UNSUPPORTED_CURRENCY(
      HttpStatusCode.FORBIDDEN, "PAYMENT-013",
      "아직 지원되지 않는 통화입니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
