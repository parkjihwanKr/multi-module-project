package com.memecommerce.emoji.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum EmojiExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "EMOJI-001",
      "해당 이모지를 찾을 수 없습니다."),
  REQUIRED_IMAGE_FILE(
      HttpStatusCode.BAD_REQUEST, "EMOJI-002",
      "이모지 생성 시, 이미지 파일은 필수입니다."),
  PENDING_STATUS(
      HttpStatusCode.BAD_REQUEST, "EMOJI-003",
      "아직 검토 중인 이모지입니다."),
  ALREADY_DELETED_ITEM(
      HttpStatusCode.BAD_REQUEST, "EMOJI-004",
      "이미 삭제된 이모지입니다."),
  PRIMARY_IMAGE_MUST_BE_ONE(
      HttpStatusCode.BAD_REQUEST, "EMOJI-005",
      "대표 이미지는 한 개만 설정 가능합니다."),
  CONFLICT(
      409, "EMOJI-006",
      "DynamoDB Conflict"),
  UNAUTHORIZED(
      HttpStatusCode.FORBIDDEN, "EMOJI-007",
      "해당 이모지의 접근 권한이 없습니다."),
  ALREADY_ACTIVE_STATUS(
      HttpStatusCode.BAD_REQUEST, "EMOJI-008",
      "이미 활성화된 이모지입니다."),
  SAME_DELETE_OR_RESTORE_REQUEST(
      HttpStatusCode.BAD_REQUEST, "EMOJI-009",
      "이미 저장된 상태와 똑같은 삭제/재생 요청을 하였습니다."),
  ;
  private final int status;
  private final String code;
  private final String message;

}
