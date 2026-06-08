package com.memecommerce.promotion.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum PromotionExceptionCode {
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "PROMOTION-001",
      "해당 프로모션을 찾을 수 없습니다."),
  INVALID_REGISTRATION_REQUEST(
      HttpStatusCode.BAD_REQUEST, "PROMOTION-002",
      "프로모션 등록 요청이 올바르지 않습니다."),
  PRODUCT_OWNER_MISMATCH(
      HttpStatusCode.FORBIDDEN, "PROMOTION-003",
      "프로모션은 상품 소유자만 등록할 수 있습니다."),

  REQUIRED_TABLE(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "PROMOTION-004",
      "프로모션 테이블 설정은 필수입니다."),
  REQUIRED_DDB_CLIENT(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "PROMOTION-005",
      "DynamoDB 클라이언트는 필수입니다."),
  ALREADY_EXISTS(
      409, "PROMOTION-006",
      "이미 등록된 프로모션입니다."),

  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST, "PROMOTION-007",
      "프로모션 필수 입력값이 누락되었습니다."),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST, "PROMOTION-008",
      "프로모션 입력값이 올바르지 않습니다."),
  NOT_EXIST_STATUS(
      HttpStatusCode.BAD_REQUEST, "PROMOTION-009",
      "프로모션 상태가 존재하지 않습니다."),
  IS_NOT_COMPLETED_STATUS(
      HttpStatusCode.BAD_REQUEST, "PROMOTION-010",
      "아직 완료되지 않은 프로모션 상태입니다."),
  CAN_NOT_HARD_DELETE_DATE(
      HttpStatusCode.BAD_REQUEST, "PROMOTION-011",
      "아직 1년이 지나지 않은 프로모션 기간이기에 삭제할 수 없습니다."),
  IS_NOT_DISPLAY_STATUS(
      HttpStatusCode.BAD_REQUEST, "PROMOTION-012",
      "전시 될 수 있는 프로모션 상태가 아닙니다."),
  NOT_EXIST_TYPE(
      HttpStatusCode.BAD_REQUEST, "PROMOTION-013",
      "존재하지 않는 프로모션 타입입니다."),
  NOT_MATCH_PROMOTION(
      HttpStatusCode.BAD_REQUEST, "PROMOTION-014",
      "프로모션 대상이 일치하지 않습니다."),
  GET_PRODUCTS_FORBIDDEN(
      HttpStatusCode.FORBIDDEN, "PROMOTION-015",
      "프로모션 성과를 조회할 권한이 없습니다."
  ),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
