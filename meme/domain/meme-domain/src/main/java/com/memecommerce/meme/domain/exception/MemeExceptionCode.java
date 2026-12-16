package com.memecommerce.meme.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MemeExceptionCode {

  NOT_FOUND(
      DomainHttpStatus.NOT_FOUND.getValue(),
      "MEME-001",
      "찾을 수 없는 밈입니다."),

  UNKNOWN_STATUS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-002",
      "존재하지 않는 밈 상태입니다."),

  REQUIRED_TABLE(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-003",
      "DynamoDB 테이블 이름은 필수입니다."),

  REQUIRED_FIELDS(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-004",
      "해당 필드가 필요합니다 : "),

  NOT_OWNER(
      DomainHttpStatus.FORBIDDEN.getValue(),
      "MEME-005",
      "밈의 소유자가 아니므로 수정할 권한이 없습니다."),

  SAME_REQUEST_IS_DELETED(
      DomainHttpStatus.CONFLICT.getValue(),
      "MEME-006",
      "요청하신 삭제 상태가 현재 상태와 동일합니다."),

  BAD_REQUEST_DELETE_ACTION(
      DomainHttpStatus.BAD_REQUEST.getValue(),
      "MEME-007",
      "잘못된 삭제 요청입니다."),

  CONFLICT(
      DomainHttpStatus.CONFLICT.getValue(),
      "MEME-008",
      "요청 처리 중 충돌이 발생했습니다."),
  INVALID_CATALOG_DATA(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-009",
      "밈 카탈로그 생성에 필요한 데이터가 유효하지 않습니다."),

  CATALOG_SERIALIZATION_FAILED(
      DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(),
      "MEME-010",
      "밈 카탈로그를 JSON으로 변환하지 못했습니다."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
