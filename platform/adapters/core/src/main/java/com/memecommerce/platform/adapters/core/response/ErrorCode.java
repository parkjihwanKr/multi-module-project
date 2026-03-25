package com.memecommerce.platform.adapters.core.response;

import lombok.Getter;

@Getter
public enum ErrorCode {
  INVALID_JSON("INVALID-JSON"),
  SERVER_ERROR("SERVER-ERROR"),
  BAD_REQUEST("BAD-REQUEST"),
  UNAUTHORIZED("UNAUTHORIZED"),
  FORBIDDEN("FORBIDDEN"),
  NOT_FOUND("NOT-FOUND"),
  CONFLICT("CONFLICT"),
  VALID_ERROR("VALID-ERROR"),
  ;

  private final String code;
  ErrorCode(String code){
    this.code = code;
  }
}
