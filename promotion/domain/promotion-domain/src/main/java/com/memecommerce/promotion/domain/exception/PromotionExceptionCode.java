package com.memecommerce.promotion.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PromotionExceptionCode {
  OPERATION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "PROMOTION-018",
      "프로모션 처리에 실패했습니다."),

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(), "PROMOTION-001",
      "해당 프로모션을 찾을 수 없습니다."),

  INVALID_REGISTRATION_REQUEST(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PROMOTION-002",
      "프로모션 등록 요청이 올바르지 않습니다."),

  PRODUCT_OWNER_MISMATCH(
      DomainHttpStatus.FORBIDDEN.getValue(), "PROMOTION-003",
      "프로모션은 상품 소유자만 등록할 수 있습니다."),

  REQUIRED_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "PROMOTION-004",
      "프로모션 테이블 설정은 필수입니다."),

  REQUIRED_DDB_CLIENT(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "PROMOTION-005",
      "DynamoDB 클라이언트는 필수입니다."),

  ALREADY_EXISTS(
      DomainHttpStatus.CONFLICT.getValue(), "PROMOTION-006",
      "이미 등록된 프로모션입니다."),

  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PROMOTION-007",
      "프로모션 필수 입력값이 누락되었습니다."),

  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PROMOTION-008",
      "프로모션 입력값이 올바르지 않습니다."),

  NOT_EXIST_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PROMOTION-009",
      "존재하지 않는 프로모션 상태입니다."),

  IS_NOT_COMPLETED_STATUS(
      DomainHttpStatus.CONFLICT.getValue(), "PROMOTION-010",
      "아직 완료되지 않은 프로모션 상태입니다."),

  CAN_NOT_HARD_DELETE_DATE(
      DomainHttpStatus.CONFLICT.getValue(), "PROMOTION-011",
      "프로모션 종료 후 1년이 지나지 않아 삭제할 수 없습니다."),

  IS_NOT_DISPLAY_STATUS(
      DomainHttpStatus.CONFLICT.getValue(), "PROMOTION-012",
      "전시할 수 없는 프로모션 상태입니다."),

  NOT_EXIST_TYPE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PROMOTION-013",
      "존재하지 않는 프로모션 타입입니다."),

  NOT_MATCH_PROMOTION(
      DomainHttpStatus.BAD_REQUEST.getValue(), "PROMOTION-014",
      "프로모션 대상이 일치하지 않습니다."),

  GET_PRODUCTS_FORBIDDEN(
      DomainHttpStatus.FORBIDDEN.getValue(), "PROMOTION-015",
      "프로모션 성과를 조회할 권한이 없습니다."),

  CAN_NOT_UPDATE(
      DomainHttpStatus.CONFLICT.getValue(), "PROMOTION-016",
      "프로모션을 수정할 수 없는 상태입니다."),
  UNAUTHORIZED(
      DomainHttpStatus.FORBIDDEN.getValue(), "PROMOTION-017",
      "프로모션에 접근할 수 없는 권한입니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
