package com.memecommerce.file.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum FileExceptionCode {
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "FILE-001", "해당 파일을 찾을 수 없습니다."),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST, "FILE-002", "잘못된 파일 요청입니다."),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST, "FILE-003", "필수 입력값이 누락되었습니다."),
  UNSUPPORTED_TYPE(
      HttpStatusCode.BAD_REQUEST, "FILE-004","지원되지 않는 업로드 타입입니다.")

  ,;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}


