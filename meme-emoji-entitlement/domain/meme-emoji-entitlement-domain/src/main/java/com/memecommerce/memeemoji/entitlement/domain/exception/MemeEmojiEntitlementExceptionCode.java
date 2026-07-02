package com.memecommerce.memeemoji.entitlement.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MemeEmojiEntitlementExceptionCode {
  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "MEME-EMOJI-ENTITLEMENT-001",
      "해당 밈모지 찾을 수 없습니다."),
  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-EMOJI-ENTITLEMENT-002",
      "밈 이모지 소유 팩 요청 값이 올바르지 않습니다."),
  REQUIRED_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-EMOJI-ENTITLEMENT-003",
      "밈모지 소유자 팩 테이블 이름이 설정되지 않았습니다."),
  REQUIRED_DDB_CLIENT(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-EMOJI-ENTITLEMENT-004",
      "밈모지 소유자 팩 DynamoDB 클라이언트가 연결되지 않았습니다."),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
