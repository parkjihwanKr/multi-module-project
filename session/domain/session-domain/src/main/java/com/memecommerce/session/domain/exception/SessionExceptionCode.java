package com.memecommerce.session.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SessionExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(), "SESSION-001",
      "세션을 찾을 수 없습니다."),

  DYNAMODB_CLIENT_REQUIRED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-002",
      "DynamoDB 클라이언트가 구성되지 않았습니다."),

  INFRA_COMPONENT_REQUIRED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-003",
      "세션 인프라 구성 요소가 주입되지 않았습니다 : "),

  TABLE_NAME_REQUIRED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-004",
      "세션 테이블 이름이 구성되지 않았습니다."),

  ALREADY_EXISTS(
      DomainHttpStatus.CONFLICT.getValue(), "SESSION-005",
      "세션이 이미 존재합니다."),

  REQUIRED_FIELD(
      DomainHttpStatus.BAD_REQUEST.getValue(), "SESSION-006",
      "세션 필수 필드가 누락되었습니다 : "),

  SESSION_TYPE_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(), "SESSION-007",
      "요청한 세션 타입과 저장된 세션 타입이 일치하지 않습니다."),

  INVALID_SESSION_TYPE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "SESSION-008",
      "지원하지 않는 세션 타입입니다 : "),

  INVALID_REFRESH_TTL(
      DomainHttpStatus.BAD_REQUEST.getValue(), "SESSION-009",
      "refresh TTL은 0보다 커야 합니다."),

  KMS_CLIENT_REQUIRED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-010",
      "KMS 클라이언트가 구성되지 않았습니다."),

  KMS_KEY_REQUIRED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-011",
      "SESSION_KMS_KEY_ID가 구성되지 않았습니다."),

  REFRESH_TOKEN_ENCRYPTION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-012",
      "refresh token 암호화에 실패했습니다."),

  REFRESH_TOKEN_DECRYPTION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-013",
      "refresh token 복호화에 실패했습니다."),

  SESSION_ID_HASH_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-014",
      "sessionId 해시 생성에 실패했습니다."),

  INVALID_STORED_SESSION(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-015",
      "저장된 세션 데이터가 올바르지 않습니다 : "),

  DYNAMODB_OPERATION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-016",
      "세션 DynamoDB 작업에 실패했습니다."),

  WIRING_CONFIGURATION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "SESSION-017",
      "세션 인프라 구성에 실패했습니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}