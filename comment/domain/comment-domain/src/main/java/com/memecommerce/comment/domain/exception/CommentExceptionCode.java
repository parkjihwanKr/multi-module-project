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
  CREATE_SELLER_POST_USER_FORBIDDEN(
      HttpStatusCode.FORBIDDEN, "COMMENT-008",
      "USER 권한 사용자는 SELLER 대상 게시글에 댓글을 생성할 수 없습니다."),
  CREATE_ADMIN_POST_NON_ADMIN_FORBIDDEN(
      HttpStatusCode.FORBIDDEN, "COMMENT-009",
      "ADMIN 권한 사용자만 ADMIN 대상 게시글에 댓글을 생성할 수 있습니다."),
  PATCH_CONTEXT_REQUIRED(
      HttpStatusCode.FORBIDDEN, "COMMENT-010",
      "댓글 수정 검증에 필요한 요청자 또는 댓글 정보가 없습니다."),
  PATCH_COMMENT_ID_MISMATCH(
      HttpStatusCode.FORBIDDEN, "COMMENT-011",
      "수정 요청 댓글 id와 조회된 댓글 id가 일치하지 않습니다."),
  PATCH_REQUESTER_MISMATCH(
      HttpStatusCode.FORBIDDEN, "COMMENT-012",
      "수정 요청자와 인증된 사용자가 일치하지 않습니다."),
  PATCH_NOT_AUTHOR(
      HttpStatusCode.FORBIDDEN, "COMMENT-013",
      "댓글 작성자만 댓글을 수정할 수 있습니다."),
  DELETE_CONTEXT_REQUIRED(
      HttpStatusCode.FORBIDDEN, "COMMENT-014",
      "댓글 삭제 검증에 필요한 요청자 또는 댓글 정보가 없습니다."),
  DELETE_NOT_AUTHOR_OR_ADMIN(
      HttpStatusCode.FORBIDDEN, "COMMENT-015",
      "댓글 작성자 또는 관리자만 댓글을 삭제할 수 있습니다."),
  CREATE_REPLY_CONTEXT_REQUIRED(
      HttpStatusCode.FORBIDDEN, "COMMENT-016",
      "Reply creation context is required."),
  CREATE_REPLY_REQUESTER_MISMATCH(
      HttpStatusCode.FORBIDDEN, "COMMENT-017",
      "Reply requester does not match authenticated user."),
  VALIDATION_GET_COMMENT_PAGE_CONTEXT_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-018",
      "Comment page query context is required."),
  VALIDATION_COMMENT_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-019",
      "Comment is required."),
  VALIDATION_COMMENT_ID_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-020",
      "Comment id is required."),
  VALIDATION_POST_ID_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-021",
      "Post id is required."),
  VALIDATION_USER_SUB_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-022",
      "User sub is required."),
  VALIDATION_CONTENT_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-023",
      "Comment content is required."),
  VALIDATION_TIMESTAMP_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-024",
      "Comment timestamp is required."),
  VALIDATION_SOFT_DELETE_COMMAND_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-025",
      "Soft delete command is required."),
  VALIDATION_PATCH_COMMAND_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-026",
      "Patch command is required."),
  VALIDATION_INCREASE_REPLY_COUNT_COMMAND_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-027",
      "Increase reply count command is required."),
  VALIDATION_REPLY_COUNT_INCREMENT_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "COMMENT-028",
      "Reply count increment must be positive."),
  PATCH_REPLY_PARENT_MISMATCH(
      HttpStatusCode.FORBIDDEN, "COMMENT-029",
      "Reply parent comment id does not match request."),
  GET_REPLY_PAGE_CONTEXT_REQUIRED(
      HttpStatusCode.FORBIDDEN, "COMMENT-030",
      "Reply page context is required."),
  GET_REPLY_PAGE_PARENT_MISMATCH(
      HttpStatusCode.FORBIDDEN, "COMMENT-031",
      "Reply page parent comment id does not match request."),
  GET_REPLY_PAGE_REQUESTER_MISMATCH(
      HttpStatusCode.FORBIDDEN, "COMMENT-032",
      "Reply page requester does not match authenticated user."),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
