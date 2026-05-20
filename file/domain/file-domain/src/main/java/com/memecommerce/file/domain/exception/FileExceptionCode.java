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
      HttpStatusCode.BAD_REQUEST, "FILE-004","지원되지 않는 업로드 타입입니다."),
  INVALID_FILES_EMPTY(
      HttpStatusCode.BAD_REQUEST, "FILE-005", "files가 비어있습니다."),
  INVALID_FILE_META(
      HttpStatusCode.BAD_REQUEST, "FILE-006", "file meta 형식에 맞지 않습니다."),
  TOO_MANY_FILES(
      HttpStatusCode.BAD_REQUEST, "FILE-007", "업로드 가능한 파일 개수를 초과했습니다."),
  FILE_TOO_LARGE(
      HttpStatusCode.BAD_REQUEST, "FILE-008", "파일 크기가 제한을 초과했습니다."),
  REQUIRED_DDB_CLIENT(
      HttpStatusCode.BAD_REQUEST, "FILE-009", "DynamoClient와 연결되지 않았습니다."),
  REQUIRED_TABLE(
      HttpStatusCode.BAD_REQUEST, "FILE-010", "file table과 연결되지 않았습니다."),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}


