package com.memecommerce.memeemoji.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum MemeEmojiExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "MEME-EMOJI-001",
      "해당 이모지를 찾을 수 없습니다."),
  REQUIRED_IMAGE_FILE(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-002",
      "이모지 생성 시, 이미지 파일은 필수입니다."),
  PENDING_STATUS(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-003",
      "아직 검토 중인 이모지입니다."),
  ALREADY_DELETED_ITEM(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-004",
      "이미 삭제된 이모지입니다."),
  PRIMARY_IMAGE_MUST_BE_ONE(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-005",
      "대표 이미지는 한 개만 설정 가능합니다."),
  CONFLICT(
      409, "MEME-EMOJI-006",
      "DynamoDB Conflict"),
  UNAUTHORIZED(
      HttpStatusCode.FORBIDDEN, "MEME-EMOJI-007",
      "해당 이모지의 접근 권한이 없습니다."),
  ALREADY_ACTIVE_STATUS(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-008",
      "이미 활성화된 이모지입니다."),
  SAME_DELETE_OR_RESTORE_REQUEST(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-009",
      "이미 저장된 상태와 똑같은 삭제/재생 요청을 하였습니다."),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-010",
      "해당하는 필드는 필수 값입니다. : "),
  MUST_BE_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-011",
      "해당하는 필드는 양수여야합니다. : "),
  NOT_ALLOW_TRANSIT_STATUS(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-012",
      "해당하는 상태는 전이 불가능한 상태입니다. : "
  ),
  ACTOR_REQUIRED(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-013",
      "밈모지을 활성화할 수 있는 주체가 아닙니다. "),
  UNSUPPORTED_ACTOR(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-014",
      "지원하지 않는 주체의 접근입니다. "),
  DERIVATIVE_NOT_ALLOWED(
  HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-015",
  "이모지 소유자가 2차 가공을 허용하지 않았습니다. "),
  NOT_COMPLETED_PAYMENT(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-016",
      "아직 결제가 완료되지 않았습니다."),
  ALREADY_DRAFT_COMPLETED_STATUS(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-017",
      "이미 초안이 완료된 상태입니다."),
  IMAGE_MAX_SIZE(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-018",
      "이미지는 최대 10개까지 요청 가능합니다."),
  NOT_EXIST_REQUESTED_IMAGE_DECISION(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-019",
      "요청된 이미지 평가를 받지 못했습니다."
  ),
  INFRA_CONFIGURATION_ERROR(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "MEME-EMOJI-020",
      "이모지 인프라 설정 값이 올바르지 않습니다."),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-021",
      "현재 파라미터가 일치하지 않습니다."
  ),
  REQUEST_LIMIT_EXCEEDED(
      HttpStatusCode.BAD_REQUEST, "MEME-EMOJI-022",
      "밈모지 리퀘스트 횟수를 모두 소진하였습니다."),
  ;
  private final int status;
  private final String code;
  private final String message;

}
