package com.memecommerce.emoji.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum EmojiExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(), "EMOJI-001",
      "이모지 팩을 찾을 수 없습니다."),
  REQUIRED_IMAGE_FILE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "EMOJI-002",
      "이모지 이미지 파일은 필수입니다."),
  PENDING_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "EMOJI-003",
      "이모지 팩은 현재 승인 대기 상태입니다."),
  ALREADY_DELETED_ITEM(
      DomainHttpStatus.BAD_REQUEST.getValue(), "EMOJI-004",
      "이모지 팩은 이미 삭제된 상태입니다."),
  PRIMARY_IMAGE_MUST_BE_ONE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "EMOJI-005",
      "대표 이미지는 반드시 하나만 지정해야합니다."),
  CONFLICT(
      409, "EMOJI-006",
      "DynamoDB 처리 중 충돌이 발생했습니다."),
  UNAUTHORIZED(
      DomainHttpStatus.FORBIDDEN.getValue(), "EMOJI-007",
      "해당 이모지 팩에 접근할 권한이 없습니다."),
  ALREADY_ACTIVE_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "EMOJI-008",
      "이모지 팩은 이미 활성화된 상태입니다."),
  SAME_DELETE_OR_RESTORE_REQUEST(
      DomainHttpStatus.BAD_REQUEST.getValue(), "EMOJI-009",
      "삭제 또는 복구 요청이 현재 상태와 동일합니다."),
  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(), "EMOJI-010",
      "이모지 팩 요청 값이 올바르지 않습니다."),
  REQUIRED_IMAGE_DECISIONS(
      DomainHttpStatus.BAD_REQUEST.getValue(), "EMOJI-011",
      "이미지 승인/거부 여부에 대한 결정은 필수적으로 입력해야합니다."),
  VER_IS_POSITIVE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "EMOJI-012",
      "이모지 버전은 양수로 이루어져야합니다."),
  NOT_FOUND_IMAGE_REF(
      DomainHttpStatus.NOT_FOUND.getValue(), "EMOJI-013",
      "이모지 이미지를 찾을 수 없습니다."),
  INFRA_CONFIGURATION_ERROR(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "EMOJI-014",
      "이모지 인프라 설정 값이 올바르지 않습니다."),
  DDB_ERROR(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "EMOJI-015",
      "이모지 DynamoDB 요청 처리 중 오류가 발생했습니다."),
  INVALID_STORED_ITEM(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "EMOJI-016",
      "저장된 이모지 항목의 속성 값이 올바르지 않습니다."),
  REJECTED_STATUS_CANNOT_RESTORE(
      DomainHttpStatus.BAD_REQUEST.getValue(), "EMOJI-017",
      "거절된 이모지 팩은 복구할 수 없습니다."),
  EXTERNAL_FILE_ERROR(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "EMOJI-018",
      "이모지 파일 요청 처리 중 오류가 발생했습니다."),
  NOT_CHANGE_REVIEW_PENDING_STATUS(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "EMOJI-019",
      "이모지를 승인/거절할 수 없는 이모지팩 상태입니다."),
  NOT_ALLOW_UPDATE_STATUS(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "EMOJI-020",
      "이모지를 업데이트 할 수 없는 상태입니다."),
  ;

  private final int status;
  private final String code;
  private final String message;
}