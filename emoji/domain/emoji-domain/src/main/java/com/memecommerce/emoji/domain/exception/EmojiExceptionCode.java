package com.memecommerce.emoji.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum EmojiExceptionCode {

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "EMOJI-001",
      "Emoji pack was not found."),
  REQUIRED_IMAGE_FILE(
      HttpStatusCode.BAD_REQUEST, "EMOJI-002",
      "Emoji image file is required."),
  PENDING_STATUS(
      HttpStatusCode.BAD_REQUEST, "EMOJI-003",
      "Emoji pack is pending review."),
  ALREADY_DELETED_ITEM(
      HttpStatusCode.BAD_REQUEST, "EMOJI-004",
      "Emoji pack is already deleted."),
  PRIMARY_IMAGE_MUST_BE_ONE(
      HttpStatusCode.BAD_REQUEST, "EMOJI-005",
      "Primary image must be exactly one."),
  CONFLICT(
      409, "EMOJI-006",
      "DynamoDB Conflict"),
  UNAUTHORIZED(
      HttpStatusCode.FORBIDDEN, "EMOJI-007",
      "User is not authorized for this emoji pack."),
  ALREADY_ACTIVE_STATUS(
      HttpStatusCode.BAD_REQUEST, "EMOJI-008",
      "Emoji pack is already active."),
  SAME_DELETE_OR_RESTORE_REQUEST(
      HttpStatusCode.BAD_REQUEST, "EMOJI-009",
      "Delete or restore request matches current state."),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST, "EMOJI-010",
      "Invalid emoji pack request."),
  REQUIRED_IMAGE_DECISIONS(
      HttpStatusCode.BAD_REQUEST, "EMOJI-011",
      "이미지 승인/거부 여부에 대한 결정은 필수적으로 입력해야합니다."),
  VER_IS_POSITIVE(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "EMOJI-012",
      "이모지 버전은 양수로 이루어져야합니다."),
  ;
  private final int status;
  private final String code;
  private final String message;

}