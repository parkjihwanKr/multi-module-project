package com.memecommerce.post.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PostExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(), "POST-001",
      "해당 게시글을 찾을 수 없습니다."),
  MAX_IMAGE_COUNT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "POST-002",
      "게시글 이미지는 최대 10개까지 등록할 수 있습니다."),
  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "POST-003",
      "잘못된 요청 파라미터입니다."),
  CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(), "POST-004",
      "게시글 처리 중 동시성 충돌이 발생했습니다."),
  UNAUTHORIZED_CREATE_OR_UPDATE(
      DomainHttpStatus.FORBIDDEN.getValue(), "POST-005",
      "게시글 생성 또는 수정 권한이 없습니다."),
  NOT_EXIST_ACCESS_LEVEL(
      DomainHttpStatus.BAD_REQUEST.getValue(), "POST-006",
      "존재하지 않는 게시글 접근 권한입니다."),
  CAN_NOT_RESTORE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "POST-007",
      "삭제되지 않은 게시글은 복구할 수 없습니다."),
  ALREADY_DELETE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "POST-008",
      "이미 삭제된 게시글입니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}