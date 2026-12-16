package com.memecommerce.reaction.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ReactionExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(), "REACTION-001",
      "해당 리액션을 찾을 수 없습니다."),

  CREATE_CONTEXT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(), "REACTION-002",
      "리액션 생성에 필요한 정보가 없습니다."),

  CREATE_REQUESTER_MISMATCH(
      DomainHttpStatus.FORBIDDEN.getValue(), "REACTION-003",
      "리액션 생성 요청자와 인증된 사용자가 일치하지 않습니다."),

  CREATE_POST_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(), "REACTION-004",
      "리액션 대상 게시글이 요청한 게시글과 일치하지 않습니다."),

  CREATE_EMOJI_CONTEXT_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(), "REACTION-005",
      "리액션 이모지 정보가 요청과 일치하지 않습니다."),

  CREATE_POST_ACCESS_FORBIDDEN(
      DomainHttpStatus.FORBIDDEN.getValue(), "REACTION-006",
      "해당 게시글에는 리액션을 생성할 수 없습니다."),

  NOT_EXIST_ACCESS_LEVEL(
      DomainHttpStatus.BAD_REQUEST.getValue(), "REACTION-007",
      "지원하지 않는 게시글 접근 권한입니다."),

  REQUIRED_DYNAMO_CLIENT(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "REACTION-008",
      "DynamoDB 클라이언트는 필수입니다."),

  REQUIRED_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "REACTION-009",
      "DynamoDB 테이블 이름은 필수입니다."),

  CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(), "REACTION-010",
      "리액션 처리 중 동시성 충돌이 발생했습니다."),

  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "REACTION-011",
      "리액션 요청이 올바르지 않습니다."),

  ALREADY_EXISTS(
      DomainHttpStatus.CONFLICT.getValue(), "REACTION-012",
      "이미 존재하는 리액션입니다."),

  CREATE_COMMENT_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(), "REACTION-013",
      "리액션 대상 댓글이 요청한 댓글과 일치하지 않습니다."),

  NOT_MATCH_SUB(
      DomainHttpStatus.FORBIDDEN.getValue(), "REACTION-014",
      "리액션 소유자와 인증된 사용자가 일치하지 않습니다."),

  CANCEL_CONTEXT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(), "REACTION-015",
      "리액션 취소에 필요한 정보가 없습니다."),

  CANCEL_REACTION_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(), "REACTION-016",
      "취소 대상 리액션이 요청한 리액션과 일치하지 않습니다."),

  CANCEL_REQUESTER_MISMATCH(
      DomainHttpStatus.FORBIDDEN.getValue(), "REACTION-017",
      "리액션 취소 요청자와 리액션 소유자가 일치하지 않습니다."),

  RETURN_TYPE_EMOJI(
      DomainHttpStatus.BAD_REQUEST.getValue(), "REACTION-018",
      "리액션 이모지 타입은 이모지 타입으로만 반환할 수 있습니다."),

  POST_DELETED_REQUEST_FORBIDDEN(
      DomainHttpStatus.CONFLICT.getValue(), "REACTION-019",
      "삭제된 게시글에는 리액션 요청을 수행할 수 없습니다."),
  ENTITLEMENT_REQUIRED(
      DomainHttpStatus.FORBIDDEN.getValue(), "REACTION-020",
      "보유 중인 이모지만 사용할 수 있습니다.");


  private final int httpStatus;
  private final String errorCode;
  private final String message;
}