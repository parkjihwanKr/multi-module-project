package com.memecommerce.user.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum UserExceptionCode {
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "USER-001","유저를 찾을 수 없습니다."),
  NOT_EXIST_SUB(
      HttpStatusCode.FORBIDDEN, "USER-002","인식번호와 일치하는 유저가 없습니다."),
  REQUIRED_FILES(
      HttpStatusCode.BAD_REQUEST, "USER-003",
      "유저 역할 변경 시에 이미지 최소 1개에서 최대 3개, 증명서 최소 1개에서 3개가 필요합니다."),
  REQUEST_SAME_ROLE(
      HttpStatusCode.BAD_REQUEST, "USER-004",
      "현재 등록되어있는 역할과 똑같은 요청을 하였습니다. 다시 시도해주세요."),
  REQUEST_NOT_BLANK(
      HttpStatusCode.BAD_REQUEST, "USER-005",
      "필수 입력란입니다."),
  UNAUTHORIZED_USER(
      HttpStatusCode.BAD_REQUEST, "USER-006",
      "유저 권한으로 접근할 수 없습니다."),
  NOT_EXIST_ROLE(
      HttpStatusCode.BAD_REQUEST, "USER-006",
      "존재하지 않는 역할을 요청하였습니다."),
  NOT_FIND_CERT_OR_IMAGE(
      HttpStatusCode.BAD_REQUEST, "USER-007",
      "바꾸려는 파일을 찾지 못했습니다."),
  UNSUPPORTED_PROVIDER(
      HttpStatusCode.BAD_REQUEST, "USER-008",
      "지원되지 않는 OAUTH2 서비스를 요청하였습니다."),
  INVALID_EMAIL_FORMAT(
      HttpStatusCode.BAD_REQUEST, "USER-009",
      "지원되지 않는 이메일 형식입니다."),
  INVALID_FORMAT(
      HttpStatusCode.BAD_REQUEST, "USER-010",
      "지원되지 않는 형식입니다. 필드 명 : ")
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}