package com.memecommerce.comment.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum CommentExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "COMMENT-001",
      "해당 답글을 찾을 수 없습니다."),
  CONFLICT(
      409, "COMMENT-002",
      "많은 요청으로 인해, DDB 저장 과정에서 충돌 오류 발생하였습니다."),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST, "COMMENT-003", null),
  UNAUTHORIZED_CREATE(
      HttpStatusCode.FORBIDDEN, "COMMENT-004",
      "게시글 댓글을 생성할 권한이 없습니다."),
  UNAUTHORIZED_UPDATE(
      HttpStatusCode.FORBIDDEN, "COMMENT-005",
      "게시글 댓글을 수정할 권한이 없습니다."),
  UNAUTHORIZED_DELETE(
      HttpStatusCode.FORBIDDEN, "COMMENT-006",
      "게시글 댓글을 삭제할 권한이 없습니다."),
  NOT_EXIST_ACCESS_LEVEL(
      HttpStatusCode.BAD_REQUEST, "COMMENT-007",
      "존재하지 않는 댓글 권한으로 요청하였습니다."),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
