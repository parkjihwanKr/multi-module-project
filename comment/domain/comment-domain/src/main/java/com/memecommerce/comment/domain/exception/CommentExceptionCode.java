package com.memecommerce.comment.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum CommentExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "COMMENT-001",
      "해당 답글을 찾을 수 없습니다."
  ),

  CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(),
      "COMMENT-002",
      "많은 요청으로 인해, DDB 저장 과정에서 충돌 오류 발생하였습니다."
  ),

  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-003",
      null
  ),

  UNAUTHORIZED_CREATE(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-004",
      "게시글 댓글을 생성할 권한이 없습니다."
  ),

  UNAUTHORIZED_UPDATE(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-005",
      "게시글 댓글을 수정할 권한이 없습니다."
  ),

  UNAUTHORIZED_DELETE(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-006",
      "게시글 댓글을 삭제할 권한이 없습니다."
  ),

  NOT_EXIST_ACCESS_LEVEL(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-007",
      "존재하지 않는 댓글 권한으로 요청하였습니다."
  ),

  CREATE_SELLER_POST_USER_FORBIDDEN(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-008",
      "USER 권한 사용자는 SELLER 대상 게시글에 댓글을 생성할 수 없습니다."
  ),

  CREATE_ADMIN_POST_NON_ADMIN_FORBIDDEN(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-009",
      "ADMIN 권한 사용자만 ADMIN 대상 게시글에 댓글을 생성할 수 있습니다."
  ),

  PATCH_CONTEXT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-010",
      "댓글 수정 검증에 필요한 요청자 또는 댓글 정보가 없습니다."
  ),

  PATCH_COMMENT_ID_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-011",
      "수정 요청 댓글 id와 조회된 댓글 id가 일치하지 않습니다."
  ),

  PATCH_REQUESTER_MISMATCH(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-012",
      "수정 요청자와 인증된 사용자가 일치하지 않습니다."
  ),

  PATCH_NOT_AUTHOR(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-013",
      "댓글 작성자만 댓글을 수정할 수 있습니다."
  ),

  DELETE_CONTEXT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-014",
      "댓글 삭제 검증에 필요한 요청자 또는 댓글 정보가 없습니다."
  ),

  DELETE_NOT_AUTHOR_OR_ADMIN(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-015",
      "댓글 작성자 또는 관리자만 댓글을 삭제할 수 있습니다."
  ),

  CREATE_REPLY_CONTEXT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-016",
      "답글 생성 검증에 필요한 정보가 없습니다."
  ),

  CREATE_REPLY_REQUESTER_MISMATCH(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-017",
      "답글 생성 요청자와 인증된 사용자가 일치하지 않습니다."
  ),

  VALIDATION_GET_COMMENT_PAGE_CONTEXT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-018",
      "댓글 페이지 조회 검증에 필요한 정보가 없습니다."
  ),

  VALIDATION_COMMENT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-019",
      "댓글 정보가 필요합니다."
  ),

  VALIDATION_COMMENT_ID_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-020",
      "댓글 id가 필요합니다."
  ),

  VALIDATION_POST_ID_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-021",
      "게시글 id가 필요합니다."
  ),

  VALIDATION_USER_SUB_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-022",
      "사용자 sub가 필요합니다."
  ),

  VALIDATION_CONTENT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-023",
      "댓글 내용이 필요합니다."
  ),

  VALIDATION_TIMESTAMP_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-024",
      "댓글 시간이 필요합니다."
  ),

  VALIDATION_SOFT_DELETE_COMMAND_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-025",
      "댓글 삭제 명령 정보가 필요합니다."
  ),

  VALIDATION_PATCH_COMMAND_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-026",
      "댓글 수정 명령 정보가 필요합니다."
  ),

  VALIDATION_INCREASE_REPLY_COUNT_COMMAND_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-027",
      "답글 수 증가 명령 정보가 필요합니다."
  ),

  VALIDATION_REPLY_COUNT_INCREMENT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-028",
      "답글 수 증가 값은 양수여야 합니다."
  ),

  PATCH_REPLY_PARENT_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-029",
      "답글의 부모 댓글 id와 요청의 부모 댓글 id가 일치하지 않습니다."
  ),

  GET_REPLY_PAGE_CONTEXT_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-030",
      "답글 페이지 조회 검증에 필요한 정보가 없습니다."
  ),

  GET_REPLY_PAGE_PARENT_MISMATCH(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "COMMENT-031",
      "답글 페이지 조회 대상 부모 댓글 id가 요청과 일치하지 않습니다."
  ),

  GET_REPLY_PAGE_REQUESTER_MISMATCH(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "COMMENT-032",
      "답글 페이지 조회 요청자와 인증된 사용자가 일치하지 않습니다."
  ),

  POST_DELETED_REQUEST_FORBIDDEN(
      DomainHttpStatus.CONFLICT.getValue(),
      "COMMENT-033",
      "삭제된 게시글에는 댓글 요청을 수행할 수 없습니다."
  ),
  CATALOG_NOT_AVAILABLE(DomainHttpStatus.NOT_FOUND.getValue(), "COMMENT-034",
      "댓글을 작성할 수 있는 상품 카탈로그가 아닙니다."),
  CATALOG_COMMENT_FORBIDDEN(DomainHttpStatus.FORBIDDEN.getValue(), "COMMENT-035",
      "해당 상품 후기 또는 답글에 접근할 권한이 없습니다."),
  INVALID_RATING(DomainHttpStatus.BAD_REQUEST.getValue(), "COMMENT-036",
      "별점은 1점부터 5점까지 입력해야 합니다."),
  MODERATION_CRITERIA_NOT_MET(DomainHttpStatus.BAD_REQUEST.getValue(), "COMMENT-037",
      "공개된 욕설·금지어 기준에 해당하지 않아 숨길 수 없습니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
