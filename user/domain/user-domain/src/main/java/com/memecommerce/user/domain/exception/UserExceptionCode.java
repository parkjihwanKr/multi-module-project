package com.memecommerce.user.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum UserExceptionCode {
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "USER-001", "User not found."),
  NOT_EXIST_SUB(
      HttpStatusCode.FORBIDDEN, "USER-002", "User sub does not exist."),
  REQUIRED_FILES(
      HttpStatusCode.BAD_REQUEST, "USER-003", "Required files are missing."),
  REQUEST_SAME_ROLE(
      HttpStatusCode.BAD_REQUEST, "USER-004", "Requested role is already assigned."),
  REQUEST_NOT_BLANK(
      HttpStatusCode.BAD_REQUEST, "USER-005", "Required input is blank."),
  UNAUTHORIZED_USER(
      HttpStatusCode.BAD_REQUEST, "USER-006", "Unauthorized user."),
  NOT_EXIST_ROLE(
      HttpStatusCode.BAD_REQUEST, "USER-006", "Role does not exist."),
  NOT_FIND_CERT_OR_IMAGE(
      HttpStatusCode.BAD_REQUEST, "USER-007", "Certificate or image file not found."),
  UNSUPPORTED_PROVIDER(
      HttpStatusCode.BAD_REQUEST, "USER-008", "Unsupported OAuth2 provider."),
  INVALID_EMAIL_FORMAT(
      HttpStatusCode.BAD_REQUEST, "USER-009", "Invalid email format."),
  INVALID_FORMAT(
      HttpStatusCode.BAD_REQUEST, "USER-010", "Invalid format."),
  DUPLICATE_NICKNAME(
      HttpStatusCode.BAD_REQUEST, "USER-011", "중복된 닉네임입니다."),
  CONFLICT(
      409, "USER-012", "중복된 요청으로 인한 오류입니다."),

  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
