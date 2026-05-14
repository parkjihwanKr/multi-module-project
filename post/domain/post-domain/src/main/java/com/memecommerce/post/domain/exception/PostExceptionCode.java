package com.memecommerce.post.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum PostExceptionCode{

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "POST-001",
      "해당 게시글을 찾을 수 없습니다."),
  MAX_IMAGE_COUNT(
      HttpStatusCode.BAD_REQUEST, "POST-002",
      "imageKeyList는 최대 10개까지 사용할 수 있습니다."),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST, "POST-003",
      "잘못된 파라미터가 들어가있습니다."),
  CONFLICT(
      409, "POST-004",
      "동시 요청으로 인한 처리 오류가 발생하였습니다."),
  ;
  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
