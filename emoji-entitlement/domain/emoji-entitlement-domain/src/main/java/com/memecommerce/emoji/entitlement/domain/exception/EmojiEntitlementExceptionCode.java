package com.memecommerce.emoji.entitlement.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum EmojiEntitlementExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "EMOJI-ENTITLEMENT-001",
      "소유한 이모지팩을 찾을 수 없습니다."),
  REQUIRED_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "EMOJI-ENTITLEMENT-002",
      "소유한 이모지팩 테이블 이름이 설정되지 않았습니다."),
  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "EMOJI-ENTITLEMENT-003",
      "해당 소유한 이모지팩에 누락된 필드가 존재합니다 : "),
  REQUIRED_DDB_CLIENT(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "EMOJI-ENTITLEMENT-004",
      "소유한 이모지팩DynamoDB 클라이언트가 연결되지 않았습니다."),
  INVALID_ARGUMENT(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "EMOJI-ENTITLEMENT-005",
      "잘못된 요청 파라미터입니다."),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;

}
