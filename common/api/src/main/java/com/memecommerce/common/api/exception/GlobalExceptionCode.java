package com.memecommerce.common.api.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum GlobalExceptionCode {
  // Cognito
  NOT_EXIST_SUB_DATA(
      HttpStatusCode.FORBIDDEN, "COGNITO-001", "일치하는 sub 데이터가 없습니다."),

  // SQS
  FAIL_PUBLISH_SQS(
      HttpStatusCode.BAD_REQUEST, "SQS-001", "SQS 큐에 publish 실패했습니다."),
  SQS_JSON_PARSE_ERROR(
      HttpStatusCode.BAD_REQUEST, "SQS-002", "SQS 큐 JSON 파싱에 실패했습니다."),

  // Validation
  VALIDATION_ERROR(
      HttpStatusCode.BAD_REQUEST, "VALID-001", "요청 값 검증에 실패했습니다."),
  NOT_EXIST_DOMAIN_TYPE(
      HttpStatusCode.BAD_REQUEST, "VALID-DOMAIN-TYPE-001", "존재하지 않는 도메인 형식입니다."),
  NOT_ALLOWED_HTTP_METHOD(
      HttpStatusCode.METHOD_NOT_ALLOWED, "HTTP-METHOD-001", "허용하지 않는 HTTP 메서드입니다."),

  // API Parser
  INVALID_INSTANT_FORMAT(
      HttpStatusCode.BAD_REQUEST, "API-PARSER-001", "일시 값은 ISO-8601 UTC 형식이어야 합니다."),
  INVALID_BIG_DECIMAL_FORMAT(
      HttpStatusCode.BAD_REQUEST, "API-PARSER-002", "숫자 값은 BigDecimal로 변환 가능한 형식이어야 합니다."),
  INVALID_LONG_FORMAT(
      HttpStatusCode.BAD_REQUEST, "API-PARSER-003", "숫자 값은 Long으로 변환 가능한 형식이어야 합니다."),
  INVALID_PERIOD(
      HttpStatusCode.BAD_REQUEST, "API-PARSER-004", "시작 일시는 종료 일시보다 이전이어야 합니다."),
  INVALID_REQUIRED_VALUE(
      HttpStatusCode.BAD_REQUEST, "API-PARSER-005", "필수 요청 값이 누락되었습니다."),
  INVALID_NEGATIVE_NUMBER(
      HttpStatusCode.BAD_REQUEST, "API-PARSER-006", "숫자 값은 0 이상이어야 합니다."),

  // Server
  SERVER_ERROR(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "SERVER-001", "서버 내부 오류가 발생했습니다.");

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}