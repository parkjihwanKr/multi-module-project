package com.memecommerce.inventory.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum InventoryExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "INVENTORY-001",
      "해당 재고를 찾을 수 없습니다."),
  QUANTITY_IS_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "INVENTORY-002",
      "요청하는 재고의 양은 양수여야 합니다."),
  FAILED_RETURN_ALL_NEW(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "INVENTORY-003",
      "변경은 성공 했으나, 반환 실패"),
  OUT_OF_STOCK(
      HttpStatusCode.FORBIDDEN, "INVENTORY-004",
      "해당 상품의 재고 부족"),
  UNSUPPORTED_MODE(
      HttpStatusCode.BAD_REQUEST, "INVENTORY-005",
      "재고 감소/증가에 지원되지 않은 타입입니다."),
  ALREADY_EXISTS(
      HttpStatusCode.BAD_REQUEST, "INVENTORY-006",
      "이미 해당 재고는 존재합니다."),
  BAD_REQUEST_COMMAND_PORT(
      HttpStatusCode.BAD_REQUEST, "INVENTORY-007",
      "변경된 수량이 없음에도, 명령 포트로 잘못 접근되었습니다."),
  REQUIRED_ENH_DDB(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "INVENTORY-008",
      "EnhancedDynamoDBClient 미연결 에러입니다."),
  REQUIRED_DDB(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "INVENTORY-014",
      "DynamoDBClient is required."),
  REQUIRED_TABLE(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "INVENTORY-009",
      "Inventory 테이블 이름과 현재 연결이 되지 않았습니다."),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST, "INVENTORY-010",
      "아래와 같은 필드가 미입력되었습니다 : "),
  REQUIRED_OBJECT(
      HttpStatusCode.BAD_REQUEST, "INVENTORY-011",
      "아래의 객체가 미입력되었습니다 : "),
  NOT_MATCH_RESERVED_QTY(
      HttpStatusCode.BAD_REQUEST, "INVENTORY-012",
      "예약된 수량과 주문에 필요한 수량과 일치하지 않습니다."),
  NOT_ENOUGH_STOCK(
      HttpStatusCode.BAD_REQUEST, "INVENTORY-013",
      "현재 존재하는 재고의 양보다 더 많이 요청하셨습니다."
  ),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;

}
