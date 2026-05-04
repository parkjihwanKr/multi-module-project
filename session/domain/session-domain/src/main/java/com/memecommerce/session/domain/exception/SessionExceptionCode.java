package com.memecommerce.session.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum SessionExceptionCode{

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "SESSION-001",
      "해당 주문을 찾을 수 없습니다."),
  REQUIRED_DDB(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "SESSION-002",
      "DynamoDBClient 미연결 에러입니다."),
  REQUIRED_ENH_DDB(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "SESSION-003",
      "EnhancedDynamoDBClient 미연결 에러입니다."),
  REQUIRED_TABLE(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "SESSION-004",
      "Session 테이블 이름과 현재 연결이 되지 않았습니다."),
  ALREADY_EXISTS(
      HttpStatusCode.BAD_REQUEST, "SESSION-005",
      "세션이 이미 존재합니다."),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST, "SESSION-006",
      "세션 필수 필드가 필요합니다 : "),
  NOT_MATCHED_SESSION_TYPE(
      HttpStatusCode.BAD_REQUEST, "SESSION-007",
      "세션 타입이 일치하지 않습니다.")
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}