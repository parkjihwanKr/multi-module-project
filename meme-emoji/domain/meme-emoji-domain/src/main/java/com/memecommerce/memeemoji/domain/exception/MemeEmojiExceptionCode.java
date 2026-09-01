package com.memecommerce.memeemoji.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MemeEmojiExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "MEME-EMOJI-001",
      "해당 밈모지를 찾을 수 없습니다."),

  REQUIRED_IMAGE_FILE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-002",
      "밈모지 생성 시 이미지 파일은 필수입니다."),

  PENDING_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-003",
      "아직 검토 중인 밈모지입니다."),

  ALREADY_DELETED_ITEM(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-004",
      "이미 삭제된 밈모지입니다."),

  PRIMARY_IMAGE_MUST_BE_ONE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-005",
      "대표 이미지는 한 개만 설정할 수 있습니다."),

  CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(),
      "MEME-EMOJI-006",
      "요청 처리 중 DynamoDB 충돌이 발생했습니다."),

  UNAUTHORIZED(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "MEME-EMOJI-007",
      "해당 밈모지에 접근할 권한이 없습니다."),

  ALREADY_ACTIVE_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-008",
      "이미 활성화된 밈모지입니다."),

  SAME_DELETE_OR_RESTORE_REQUEST(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-009",
      "요청하신 삭제 또는 복원 상태가 현재 상태와 동일합니다."),

  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-010",
      "해당 필드는 필수 값입니다 : "),

  MUST_BE_POSITIVE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-011",
      "해당 필드는 양수여야 합니다 : "),

  NOT_ALLOW_TRANSIT_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-012",
      "해당 상태로는 전이할 수 없습니다 : "),

  ACTOR_REQUIRED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-013",
      "밈모지를 활성화할 수 있는 주체가 필요합니다."),

  UNSUPPORTED_ACTOR(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-014",
      "지원하지 않는 주체의 접근입니다."),

  DERIVATIVE_NOT_ALLOWED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-015",
      "이모지 소유자가 2차 가공을 허용하지 않았습니다."),

  NOT_COMPLETED_PAYMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-016",
      "아직 결제가 완료되지 않았습니다."),

  ALREADY_DRAFT_COMPLETED_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-017",
      "이미 초안 작성이 완료된 상태입니다."),

  IMAGE_MAX_SIZE(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-018",
      "이미지는 최대 10개까지 요청할 수 있습니다."),

  NOT_EXIST_REQUESTED_IMAGE_DECISION(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-019",
      "요청된 이미지 평가 결과를 찾을 수 없습니다."),

  INFRA_CONFIGURATION_ERROR(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-EMOJI-020",
      "밈모지 인프라 설정 값이 올바르지 않습니다."),

  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-021",
      "요청 파라미터가 올바르지 않습니다."),

  REQUEST_LIMIT_EXCEEDED(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-022",
      "밈모지 요청 가능 횟수를 모두 소진했습니다."),
  ALREADY_REFUNDED_ITEM(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-023",
      "밈모지가 이미 환불된 상태입니다."
  ),

  DRAFT_ALREADY_EXISTS(
      DomainHttpStatus.CONFLICT.getValue(),
      "MEME-EMOJI-024",
      "이미 등록된 밈모지 초안입니다."),

  DYNAMODB_ACCESS_DENIED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-EMOJI-025",
      "밈모지 DynamoDB 접근 권한이 없습니다."),

  DYNAMODB_VALIDATION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-EMOJI-026",
      "밈모지 DynamoDB 요청 형식이 올바르지 않습니다."),

  DYNAMODB_RESOURCE_NOT_FOUND(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-EMOJI-027",
      "밈모지 DynamoDB 테이블을 찾을 수 없습니다."),

  DYNAMODB_PROCESSING_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-EMOJI-028",
      "밈모지 DynamoDB 처리에 실패했습니다."
  ),
  ;

  private final int status;
  private final String code;
  private final String message;
}
