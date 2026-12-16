package com.memecommerce.file.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum FileExceptionCode {
  OPERATION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "FILE-OPERATION-FAILED",
      "파일 처리 중 오류가 발생했습니다."),

  NOT_FOUND(DomainHttpStatus.NOT_FOUND.getValue(), "FILE-001", "해당 파일을 찾을 수 없습니다."),
  INVALID_ARGUMENT(DomainHttpStatus.BAD_REQUEST.getValue(), "FILE-002", "잘못된 파일 요청입니다."),
  REQUIRED_FIELDS(DomainHttpStatus.BAD_REQUEST.getValue(), "FILE-003", "필수 입력값이 누락되었습니다."),
  UNSUPPORTED_TYPE(DomainHttpStatus.BAD_REQUEST.getValue(), "FILE-004", "지원되지 않는 업로드 타입입니다."),
  INVALID_FILES_EMPTY(DomainHttpStatus.BAD_REQUEST.getValue(), "FILE-005", "files가 비어있습니다."),
  INVALID_FILE_META(DomainHttpStatus.BAD_REQUEST.getValue(), "FILE-006", "file meta 형식에 맞지 않습니다."),
  TOO_MANY_FILES(DomainHttpStatus.BAD_REQUEST.getValue(), "FILE-007", "업로드 가능한 파일 개수를 초과했습니다."),
  FILE_TOO_LARGE(DomainHttpStatus.BAD_REQUEST.getValue(), "FILE-008", "파일 크기가 제한을 초과했습니다."),
  REQUIRED_DDB_CLIENT(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "FILE-009", "DynamoClient와 연결되지 않았습니다."),
  REQUIRED_TABLE(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "FILE-010", "file table과 연결되지 않았습니다."),
  INVALID_FILE_KEY_PREFIX(
      DomainHttpStatus.BAD_REQUEST.getValue(), "FILE-011", "파일 key prefix가 올바르지 않습니다."),
  UNSUPPORTED_OUTBOX_EVENT_TYPE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "FILE-012", "헤당 파일 아웃박스 이벤트 타입은 지원하지 않습니다."),
  UNAUTHORIZED_ROLE(DomainHttpStatus.FORBIDDEN.getValue(), "FILE-013", "헤당 파일 안의 접근 권한이 없습니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
