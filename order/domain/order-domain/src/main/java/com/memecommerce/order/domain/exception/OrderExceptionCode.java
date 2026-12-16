package com.memecommerce.order.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum OrderExceptionCode {
  INVALID_ARGUMENT(DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-053", "잘못된 주문 요청입니다."),
  OPERATION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "ORDER-OPERATION-FAILED",
      "주문 처리 중 오류가 발생했습니다."),

  NOT_FOUND(DomainHttpStatus.NOT_FOUND.getValue(), "ORDER-001", "해당 주문을 찾을 수 없습니다."),

  NOT_MATCH_ORDER_ID(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-002", "저장된 주문 번호와 요청하신 주문 번호가 일치하지 않습니다."),

  NOT_MATCH_ORDER_KEY(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-003", "저장된 주문 키와 요청하신 주문 키가 일치하지 않습니다."),

  NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "ORDER-004",
      "상품의 개당 가격과 수량을 곱한 값이 총 가격과 일치하지 않습니다."),

  TOTAL_PRICE_IS_POSITIVE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-005", "상품의 총 가격은 양수여야 합니다."),

  TOTAL_PRICE_IS_GREATER_THAN_PRICE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "ORDER-006",
      "totalPrice는 필수 입력값이며 price 필드보다 크거나 같아야 합니다."),

  ALLOWED_PRODUCT_STATUS_PAID(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-007", "상품 상태는 'PAID'만 허용됩니다."),

  NOT_MATCH_ORDERED_SUB(
      DomainHttpStatus.FORBIDDEN.getValue(), "ORDER-008", "주문 요청자와 로그인한 사용자가 일치하지 않습니다."),

  ALLOWED_PRODUCT_STATUS_PREPARE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-009", "상품 상태는 'PREPARE'만 허용됩니다."),

  QUANTITY_IS_POSITIVE(DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-010", "요청 수량은 1 이상이어야 합니다."),

  ORDER_IS_NOT_ON_SALE(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-011", "판매 중이 아닌 상품은 주문할 수 없습니다."),

  ALLOWED_PRODUCT_STATUS_COMPLETED(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-012", "완료된 상태의 주문은 취소할 수 없습니다."),

  INVALID_STATUS(DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-013", "올바르지 않은 주문 상태입니다."),

  ALLOWED_CANCELLED(DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-014", "'CANCELLED' 상태만 허용됩니다."),

  STOCK_LOCK(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "ORDER-015", "재고 잠금 처리 중 오류가 발생했습니다."),

  EXIST_ORDER(DomainHttpStatus.CONFLICT.getValue(), "ORDER-016", "해당 상품의 주문이 이미 존재합니다."),

  FAILED_PUBLISH_SQS(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "ORDER-017",
      "주문 메시지를 SQS로 발행하는 중 오류가 발생했습니다."),

  FAILED_PARSING_JSON(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "ORDER-018",
      "주문 메시지를 JSON으로 변환하는 중 오류가 발생했습니다."),

  UNCOMPLETED_STATUS(DomainHttpStatus.CONFLICT.getValue(), "ORDER-019", "해당 주문은 미완료 상태입니다."),

  SAME_REQUEST_FLAG(
      DomainHttpStatus.CONFLICT.getValue(),
      "ORDER-020",
      "해당 주문은 이미 요청하신 상태로 처리 중이거나 처리 완료된 상태입니다."),

  NOT_MATCH_REQUEST_ORDER_AND_PRODUCT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "ORDER-021",
      "요청한 주문의 상품 정보와 저장된 주문의 상품 정보가 일치하지 않습니다."),

  CONFLICT(DomainHttpStatus.CONFLICT.getValue(), "ORDER-022", "주문 준비 처리 중 충돌이 발생했습니다."),

  NOT_ALLOWED_OVERWRITE(DomainHttpStatus.CONFLICT.getValue(), "ORDER-023", "해당 주문은 덮어쓸 수 없습니다."),

  NEED_TO_WRITE_RECIPIENT_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-024", "해당 주문에는 수령자 정보를 입력해야 합니다."),

  NOT_CANCELLABLE_STATUS(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-025", "해당 주문은 취소할 수 없는 상태입니다."),

  NOT_FOUND_CANCEL_REASON(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-026", "선택한 주문 취소 사유를 찾을 수 없습니다."),

  NOT_FOUND_STATUS(DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-027", "존재하지 않는 주문 상태입니다."),

  NOT_ALLOWED_TO_UPDATE_ORDER(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-028", "완료된 상태의 주문은 수정할 수 없습니다."),

  REFUND_RATE_IS_POSITIVE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-029", "환불 비율은 0부터 100까지 설정할 수 있습니다."),

  NOT_EXIST_REASON_CODE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-030", "존재하지 않는 취소 사유 코드입니다."),

  NOT_EXIST_OUTBOX_ORDER_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-031", "존재하지 않는 주문 아웃박스 상태 코드입니다."),

  NOT_EXIST_OUTBOX_ORDER_TYPE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-032", "존재하지 않는 주문 아웃박스 타입 코드입니다."),

  ALREADY_DONE_OR_PROCESSING(
      DomainHttpStatus.CONFLICT.getValue(),
      "ORDER-033",
      "이미 프로세스가 진행 중이거나 작업이 완료된 주문 처리 작업입니다."),

  NOT_NULL_SNAPSHOT(DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-034", "처리에 필요한 스냅샷이 없습니다."),

  NOT_MATCH_IDEMPOTENCY_KEY(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-035", "조회된 주문과 멱등성 키가 일치하지 않습니다."),

  STATUS_IS_NOT_PREPARE(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-036", "준비된 상태의 주문만 처리할 수 있습니다."),

  NOT_ALLOWED_TO_REFUND_STATUS(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-037", "환불할 수 없는 주문 상품 상태입니다."),

  WRITE_DETAILS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-038", "사유 코드가 '기타'이면 상세 사유를 작성해야 합니다."),

  NOT_BLANK_REASON_CODE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-039", "사유 코드는 필수로 작성해야 합니다."),

  NOT_MATCH_STATUS(DomainHttpStatus.CONFLICT.getValue(), "ORDER-040", "요청하신 상태가 일치하지 않습니다 : "),

  ALREADY_DELETE_OR_RESTORE(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-041", "이미 삭제되었거나 복원된 주문 상태입니다."),

  INVALID_REGISTRATION_ORDER(
      DomainHttpStatus.FORBIDDEN.getValue(), "ORDER-045", "밈모지 등록 결제는 소유자만 수량 1개로 요청할 수 있습니다."),

  INVALID_PROMOTION_ORDER(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "ORDER-046",
      "프로모션 등록 결제는 결제 대기 상태의 소유자만 수량 1개로 요청할 수 있습니다."),

  INVALID_CURSOR(DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-042", "올바르지 않은 페이지 커서입니다."),

  NOT_MATCH_ORDER_QUANTITY(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-043", "요청한 주문 수량과 저장된 주문 수량이 일치하지 않습니다."),

  NOT_ALLOWED_TO_UPDATE_DELETED_ORDER(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-044", "삭제된 주문은 수정할 수 없습니다."),

  UNAUTHORIZED(DomainHttpStatus.FORBIDDEN.getValue(), "ORDER-045", "해당 주문 조회의 권한이 없습니다."),

  LINE_PRICE_CONFLICT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-047", "같은 상품의 요청 가격이 서로 다릅니다."),

  LINE_ITEM_CHANGED(
      DomainHttpStatus.CONFLICT.getValue(), "ORDER-048", "상품 정보 또는 가격이 변경되었습니다. 다시 확인해주세요."),

  LINE_AMOUNT_OUT_OF_RANGE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-049", "주문 수량 또는 금액이 허용 범위를 초과했습니다."),

  INVALID_LINE_QUANTITY(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-050", "디지털 상품은 한 개만 구매할 수 있습니다."),
  INVALID_CART_ITEM(
      DomainHttpStatus.BAD_REQUEST.getValue(), "ORDER-051", "장바구니 항목이 주문 내용과 일치하지 않습니다."),
  BURST_ORDER_LIMIT_EXCEEDED(DomainHttpStatus.CONFLICT.getValue(), "ORDER-054", "타임세일 상품의 사용자별 주문 횟수 한도를 초과했습니다."),
  OUT_OF_STOCK(DomainHttpStatus.CONFLICT.getValue(), "ORDER-052", "상품 재고가 부족합니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
