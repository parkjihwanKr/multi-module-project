package com.memecommerce.meme.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum MemeExceptionCode {

  NOT_FOUND(
      HttpStatusCode.BAD_REQUEST,
      "MEME-001", "찾을 수 없는 밈입니다."),
  UNKNOWN_STATUS(
      HttpStatusCode.BAD_REQUEST,
      "MEME-002", "존재 하지 않는 밈 상태입니다."),
  REQUIRED_TABLE(
      HttpStatusCode.BAD_REQUEST,
      "MEME-003", "DynamoDB의 테이블이 필요합니다."),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST,
      "MEME-004", "해당 필드가 필요합니다 : "),
  NOT_OWNER(
      HttpStatusCode.BAD_REQUEST,
      "MEME-005", "밈의 소유자가 아니라, 수정할 권한이 없습니다."),
  SAME_REQUEST_IS_DELETED(
      HttpStatusCode.BAD_REQUEST,
      "MEME-006", "요청하신 삭제 상태가 똑같습니다."),
  BAD_REQUEST_DELETE_ACTION(
      HttpStatusCode.INTERNAL_SERVER_ERROR,
      "MEME-007", "잘못된 삭제 요청의 접근입니다."),
  CONFLICT(
      409, "MEME-008",
      "요청 충돌 오류"),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
