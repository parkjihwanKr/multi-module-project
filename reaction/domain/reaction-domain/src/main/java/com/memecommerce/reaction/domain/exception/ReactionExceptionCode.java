package com.memecommerce.reaction.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum ReactionExceptionCode {
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "REACTION-001",
      "해당 리액션을 찾을 수 없습니다."),;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
