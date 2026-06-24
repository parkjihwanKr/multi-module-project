package com.memecommerce.inventory.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InventoryExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "INVENTORY-001",
      "해당 재고를 찾을 수 없습니다."
  ),

  QUANTITY_IS_POSITIVE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "INVENTORY-002",
      "요청하는 재고의 양은 양수여야 합니다."
  ),

  FAILED_RETURN_ALL_NEW(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "INVENTORY-003",
      "변경은 성공 했으나, 반환 실패"
  ),

  OUT_OF_STOCK(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "INVENTORY-004",
      "해당 상품의 재고 부족"
  ),

  UNSUPPORTED_MODE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "INVENTORY-005",
      "재고 감소/증가에 지원되지 않은 타입입니다."
  ),

  ALREADY_EXISTS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "INVENTORY-006",
      "이미 해당 재고는 존재합니다."
  ),

  BAD_REQUEST_COMMAND_PORT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "INVENTORY-007",
      "변경된 수량이 없음에도, 명령 포트로 잘못 접근되었습니다."
  ),

  REQUIRED_ENH_DDB(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "INVENTORY-008",
      "EnhancedDynamoDBClient 미연결 에러입니다."
  ),

  REQUIRED_DDB(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "INVENTORY-014",
      "DynamoDBClient is required."
  ),

  REQUIRED_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "INVENTORY-009",
      "Inventory 테이블 이름과 현재 연결이 되지 않았습니다."
  ),

  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "INVENTORY-010",
      "아래와 같은 필드가 미입력되었습니다 : "
  ),

  REQUIRED_OBJECT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "INVENTORY-011",
      "아래의 객체가 미입력되었습니다 : "
  ),

  NOT_MATCH_RESERVED_QTY(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "INVENTORY-012",
      "예약된 수량과 주문에 필요한 수량과 일치하지 않습니다."
  ),

  NOT_ENOUGH_STOCK(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "INVENTORY-013",
      "현재 존재하는 재고의 양보다 더 많이 요청하셨습니다."
  ),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}