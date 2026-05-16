package com.memecommerce.post.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum PostExceptionCode{

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "POST-001",
      "해당 게시글을 찾을 수 없습니다."),
  MAX_IMAGE_COUNT(
      HttpStatusCode.BAD_REQUEST, "POST-002",
      "imageKeyList는 최대 10개까지 사용할 수 있습니다."),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST, "POST-003",
      "잘못된 파라미터가 들어가있습니다."),
  CONFLICT(
      409, "POST-004",
      "동시 요청으로 인한 처리 오류가 발생하였습니다."),
  UNAUTHORIZED_CREATE_OR_UPDATE(
      HttpStatusCode.FORBIDDEN, "POST-005",
      "게시글 생성/수정 권한이 없습니다."),
  NOT_EXIST_ACCESS_LEVEL(
      HttpStatusCode.FORBIDDEN, "POST-006",
      "존재하지 않는 권한으로 요청하였습니다."),
  CAN_NOT_RESTORE(
      HttpStatusCode.BAD_REQUEST, "POST-007",
      "삭제되지 않은 게시글에 복구 요청을 할 수 없습니다."),
  ALREADY_DELETE(
      HttpStatusCode.BAD_REQUEST, "POST-008",
      "이미 삭제된 게시글입니다."),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
