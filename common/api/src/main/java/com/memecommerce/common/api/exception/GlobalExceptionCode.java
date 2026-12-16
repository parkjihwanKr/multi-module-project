package com.memecommerce.common.api.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum GlobalExceptionCode {
  // Cognito
  NOT_EXIST_SUB_DATA(
      403, "COGNITO-001", "일치하는 sub 데이터가 없습니다."),
  NOT_EXIST_ROLE_DATA(
      403, "COGNITO-002", "일치하는 role 데이터가 없습니다."),

  // SQS
  FAIL_PUBLISH_SQS(
      502, "SQS-001", "SQS 큐에 publish 실패했습니다."),
  SQS_JSON_PARSE_ERROR(
      500, "SQS-002", "SQS 큐 JSON 파싱에 실패했습니다."),

  // Validation
  VALIDATION_ERROR(
      400, "VALID-001", "요청 값 검증에 실패했습니다."),
  NOT_EXIST_DOMAIN_TYPE(
      400, "VALID-DOMAIN-TYPE-001", "존재하지 않는 도메인 형식입니다."),
  NOT_ALLOWED_HTTP_METHOD(
      405, "HTTP-METHOD-001", "허용하지 않는 HTTP 메서드입니다."),

  // API Parser
  INVALID_INSTANT_FORMAT(
      400, "API-PARSER-001", "일시 값은 ISO-8601 UTC 형식이어야 합니다."),
  INVALID_BIG_DECIMAL_FORMAT(
      400, "API-PARSER-002", "숫자 값은 BigDecimal로 변환 가능한 형식이어야 합니다."),
  INVALID_LONG_FORMAT(
      400, "API-PARSER-003", "숫자 값은 Long으로 변환 가능한 형식이어야 합니다."),
  INVALID_PERIOD(
      400, "API-PARSER-004", "시작 일시는 종료 일시보다 이전이어야 합니다."),
  INVALID_REQUIRED_VALUE(
      400, "API-PARSER-005", "필수 요청 값이 누락되었습니다."),
  INVALID_NEGATIVE_NUMBER(
      400, "API-PARSER-006", "숫자 값은 0 이상이어야 합니다."),

  // Platform
  PLATFORM_CONFIGURATION_ERROR(500, "PLATFORM-001", "서버 기반 설정이 올바르지 않습니다."),
  PLATFORM_SERIALIZATION_ERROR(500, "PLATFORM-002", "메시지 직렬화에 실패했습니다."),
  ORIGIN_FORBIDDEN(403, "ORIGIN-001", "허용하지 않는 요청 출처입니다."),
  S3_OPERATION_FAILED(502, "S3-001", "파일 저장소 요청 처리에 실패했습니다."),
  S3_OBJECT_NOT_FOUND(404, "S3-002", "파일 저장소에 요청한 객체가 없습니다."),
  SQS_PUBLISH_FAILED(502, "SQS-003", "SQS 메시지 발행에 실패했습니다."),
  EMAIL_SCHEDULE_FAILED(502, "EMAIL-SCHEDULE-001", "이메일 예약 요청 처리에 실패했습니다."),
  EMAIL_SCHEDULE_CONFLICT(409, "EMAIL-SCHEDULE-002", "같은 이름의 이메일 예약 내용이 다릅니다."),
  EMAIL_SCHEDULE_EXPIRED(409, "EMAIL-SCHEDULE-003", "예약 시각이 지났고 기존 예약을 확인할 수 없습니다."),

  // Server
  SERVER_ERROR(
      500, "SERVER-001", "서버 내부 오류가 발생했습니다.");

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
