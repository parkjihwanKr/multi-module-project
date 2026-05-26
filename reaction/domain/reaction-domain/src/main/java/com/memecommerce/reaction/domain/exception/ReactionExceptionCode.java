package com.memecommerce.reaction.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum ReactionExceptionCode {
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "REACTION-001",
      "Reaction was not found."),
  CREATE_CONTEXT_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "REACTION-002",
      "Reaction creation context is required."),
  CREATE_REQUESTER_MISMATCH(
      HttpStatusCode.FORBIDDEN, "REACTION-003",
      "Reaction requester does not match authenticated user."),
  CREATE_POST_MISMATCH(
      HttpStatusCode.FORBIDDEN, "REACTION-004",
      "Reaction target post does not match the requested post."),
  CREATE_EMOJI_CONTEXT_MISMATCH(
      HttpStatusCode.BAD_REQUEST, "REACTION-005",
      "Reaction emoji context does not match the request."),
  CREATE_POST_ACCESS_FORBIDDEN(
      HttpStatusCode.FORBIDDEN, "REACTION-006",
      "User cannot react to this post."),
  NOT_EXIST_ACCESS_LEVEL(
      HttpStatusCode.BAD_REQUEST, "REACTION-007",
      "Post access level is not supported."),
  REQUIRED_DYNAMO_CLIENT(
      HttpStatusCode.BAD_REQUEST, "REACTION-008",
      "DynamoDB client is required."),
  REQUIRED_TABLE(
      HttpStatusCode.BAD_REQUEST, "REACTION-009",
      "DynamoDB table name is required."),
  CONFLICT(
      409, "REACTION-010",
      "Reaction write conflict occurred."),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST, "REACTION-011",
      "Reaction request is invalid."),
  ALREADY_EXISTS(
      HttpStatusCode.BAD_REQUEST, "REACTION-012",
      "Reaction already exists."),
  CREATE_COMMENT_MISMATCH(
      HttpStatusCode.FORBIDDEN, "REACTION-013",
      "Reaction target comment does not match the requested comment."),
  NOT_MATCH_SUB(
      HttpStatusCode.UNAUTHORIZED, "REACTION-014",
      "Reaction owner does not match authenticated user."),
  CANCEL_CONTEXT_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "REACTION-015",
      "Reaction cancellation context is required."),
  CANCEL_REACTION_MISMATCH(
      HttpStatusCode.FORBIDDEN, "REACTION-016",
      "Reaction cancellation target does not match the requested reaction."),
  CANCEL_REQUESTER_MISMATCH(
      HttpStatusCode.FORBIDDEN, "REACTION-017",
      "Reaction cancellation requester does not match reaction owner."),
  RETURN_TYPE_EMOJI(
      HttpStatusCode.BAD_REQUEST, "REACTION-018",
      "리액션 이모지 타입은 이모지 타입으로만 반환 가능합니다."
  ),
  POST_DELETED_REQUEST_FORBIDDEN(
      HttpStatusCode.FORBIDDEN, "REACTION-019",
      "삭제된 게시글에는 리액션 요청을 수행할 수 없습니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
