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
      "프로모션 상태가 존재하지 않습니다."
  ),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
