package com.memecommerce.order.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum OrderExceptionCode{

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "ORDER-001",
      "해당 주문을 찾을 수 없습니다."),
  NOT_MATCH_ORDER_ID(
      HttpStatusCode.BAD_REQUEST, "ORDER-002",
      "저장된 내역과 요청하신 주문 번호가 일치하지 않습니다."),
  NOT_MATCH_ORDER_KEY(
      HttpStatusCode.BAD_REQUEST, "ORDER-003",
      "저장된 내역과 요청하신 주문 키가 일치하지 않습니다."),
  NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE(
      HttpStatusCode.BAD_REQUEST, "ORDER-004",
      "상품 한 개당 가격과 수량을 곱한 값이 총 가격과 일치하지 않습니다."),
  TOTAL_PRICE_IS_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "ORDER-005",
      "상품의 총 가격은 양수여야합니다."),
  TOTAL_PRICE_IS_GREATER_THAN_PRICE(
      HttpStatusCode.BAD_REQUEST, "ORDER-006",
      "totalPrice는 필수 입력란이고, price 필드보다 항상 커야합니다."),
  ALLOWED_PRODUCT_STATUS_PAID(
      HttpStatusCode.BAD_REQUEST, "ORDER-007",
      "상품의 상태는 'PAID'만 허용 가능합니다."),
  NOT_MATCH_ORDERED_SUB(
      HttpStatusCode.BAD_REQUEST, "ORDER-008",
      "주문을 요청한 사람과 로그인한 사람과 일치하지 않습니다."),
  ALLOWED_PRODUCT_STATUS_PREPARE(
      HttpStatusCode.BAD_REQUEST, "ORDER-009",
      "상품의 상태는 'PREPARE'만 허용 가능합니다."),
  QUANTITY_IS_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "ORDER-010",
      "요청하는 수량은 1 이상이어야 합니다."),
  ORDER_IS_NOT_ON_SALE(
      HttpStatusCode.BAD_REQUEST, "ORDER-011",
      "판매 중이지 않은 상품을 주문할 수 없습니다."),
  ALLOWED_PRODUCT_STATUS_COMPLETED(
      HttpStatusCode.BAD_REQUEST, "ORDER-012",
      "상태가 완료된 주문은 취소할 수 없습니다."),
  INVALID_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-013",
      null),
  ALLOWED_CANCELLED(
      HttpStatusCode.BAD_REQUEST, "ORDER-014",
      "'CANCELLED' 상태만 허용 가능합니다."),
  STOCK_LOCK(
      HttpStatusCode.BAD_REQUEST, "ORDER-015",
      "재고 락 오류."),
  EXIST_ORDER(
      409, "ORDER-016",
      "해당 상품의 주문이 존재합니다."),
  FAILED_PUBLISH_SQS(
      500, "ORDER-017",
      "Failed to publish order message to SQS"),
  FAILED_PARSING_JSON(
      500, "ORDER-018",
      "Failed to json parsing error to SQS"),
  UNCOMPLETED_STATUS(
      400, "ORDER-019",
      "해당 주문은 미완료 상태입니다."),
  SAME_REQUEST_FLAG(
      400, "ORDER-020",
      "해당 주문은 이미 원하는 요청을 진행된 상태입니다."),
  NOT_MATCH_REQUEST_ORDER_AND_PRODUCT(
      400, "ORDER-021",
      "요청한 주문의 상품 정보와 저장된 주문의 상품 정보가 일치하지 않습니다."),
  CONFLICT(
      409, "ORDER-022", "Prepare Order Conflict"),
  NOT_ALLOWED_OVERWRITE(
      400, "ORDER-023", "해당 주문이 없어서 덮어쓰기를 할 수 없습니다."),
  NEED_TO_WRITE_RECIPIENT_FIELDS(
      HttpStatusCode.BAD_REQUEST, "ORDER-024",
      "해당 주문에는 수령인 필드를 표기해야 주문을 할 수 있습니다."),
  NOT_CANCELLABLE_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-025",
      "해당 주문은 취소할 수 없는 상태입니다."),
  NOT_FOUND_CANCEL_REASON(
      HttpStatusCode.BAD_REQUEST, "ORDER-026",
      "선택한 주문 취소 사유는 존재하지 않는 사유입니다."),
  NOT_FOUND_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-027",
      "존재하지 않는 상태입니다."),
  NOT_ALLOWED_TO_UPDATE_ORDER(
      HttpStatusCode.BAD_REQUEST, "ORDER-028",
      "상태가 완료된 주문은 수정이 불가능합니다."),
  REFUND_RATE_IS_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "ORDER-029",
      "환불 수치는 0~100까지 설정 가능합니다."),
  NOT_EXIST_REASON_CODE(
      HttpStatusCode.BAD_REQUEST, "ORDER-030",
      "존재하지 않는 취소 사유 코드입니다."),
  NOT_EXIST_OUTBOX_ORDER_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-031",
      "존재하지 않는 아웃박스 상태 코드입니다."),
  NOT_EXIST_OUTBOX_ORDER_TYPE(
      HttpStatusCode.BAD_REQUEST, "ORDER-032",
      "존재하지 않는 아웃박스 타입 코드입니다."),
  ALREADY_DONE_OR_PROCESSING(
      HttpStatusCode.BAD_REQUEST, "ORDER-033",
      "이미 프로세스 진행 중이거나 이미 작업이 끝난 주문 후처리 작업입니다."),
  NOT_NULL_SNAPSHOT(
      HttpStatusCode.BAD_REQUEST, "ORDER-034",
      "처리를 할 수 있는 스냅샷이 없습니다."),
  NOT_MATCH_IDEMPOTENCY_KEY(
      HttpStatusCode.BAD_REQUEST, "ORDER-035",
      "조회한 주문과 멱등성 키가 일치하지 않습니다."),
  STATUS_IS_NOT_PREPARE(
      HttpStatusCode.FORBIDDEN, "ORDER-036",
      "준비된 상태의 주문(재고 예약이 된 상태)만 허용됩니다."),
  NOT_ALLOWED_TO_REFUND_STATUS(
      HttpStatusCode.FORBIDDEN, "ORDER-037",
      "환불이 불가능한 주문 상품에 요청하였습니다."),
  WRITE_DETAILS(
      HttpStatusCode.BAD_REQUEST, "ORDER-038",
      "사유 코드가 '기타'면, 사유를 작성해야합니다."),
  NOT_BLANK_REASON_CODE(
      HttpStatusCode.BAD_REQUEST, "ORDER-039",
      "사유 코드는 필수로 작성되어야합니다."),
  NOT_MATCH_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-040",
      "요청하신 상태와 일치하지 않습니다. : "),
  ALREADY_DELETE_OR_RESTORE(
      HttpStatusCode.BAD_REQUEST, "ORDER-041",
      "이미 요청한 주문은 삭제되었거나 재활성화되어있는 상태입니다. "),
  INVALID_CURSOR(
      HttpStatusCode.BAD_REQUEST, "ORDER-042",
      "잘못된 페이지 커서입니다."),
  NOT_MATCH_ORDER_QUANTITY(
      HttpStatusCode.BAD_REQUEST, "ORDER-043",
      "요청한 주문 수량과 저장된 주문 수량이 일치하지 않습니다."),
  NOT_ALLOWED_TO_UPDATE_DELETED_ORDER(
      HttpStatusCode.BAD_REQUEST, "ORDER-044",
      "삭제된 주문은 수정할 수 없습니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
