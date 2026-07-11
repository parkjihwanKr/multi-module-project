package com.memecommerce.user.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UserExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(), "USER-001",
      "사용자를 찾을 수 없습니다."),

  NOT_EXIST_SUB(
      DomainHttpStatus.FORBIDDEN.getValue(), "USER-002",
      "사용자 sub가 존재하지 않습니다."),

  REQUIRED_FILES(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-003",
      "필수 파일이 누락되었습니다."),

  REQUEST_SAME_ROLE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-004",
      "요청한 역할이 이미 부여되어 있습니다."),

  REQUEST_NOT_BLANK(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-005",
      "필수 입력값은 비어 있을 수 없습니다."),

  UNAUTHORIZED_USER(
      DomainHttpStatus.FORBIDDEN.getValue(), "USER-006",
      "권한이 없는 사용자입니다."),

  NOT_EXIST_ROLE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-007",
      "존재하지 않는 역할입니다."),

  ROLE_REQUEST_NOT_ALLOWED(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-015",
      "판매자 또는 일러스트레이터 권한만 신청할 수 있습니다."),

  NOT_FIND_CERT_OR_IMAGE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-008",
      "인증서 또는 이미지 파일을 찾을 수 없습니다."),

  UNSUPPORTED_PROVIDER(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-009",
      "지원하지 않는 OAuth2 제공자입니다."),

  INVALID_EMAIL_FORMAT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-010",
      "이메일 형식이 올바르지 않습니다."),

  INVALID_FORMAT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-011",
      "입력 형식이 올바르지 않습니다."),

  DUPLICATE_NICKNAME(
      DomainHttpStatus.CONFLICT.getValue(), "USER-012",
      "중복된 닉네임입니다."),

  CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(), "USER-013",
      "중복된 요청으로 인한 충돌이 발생했습니다."),

  MATCH_NICKNAME(
      DomainHttpStatus.BAD_REQUEST.getValue(), "USER-014",
      "변경하려는 닉네임이 현재 닉네임과 같습니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
