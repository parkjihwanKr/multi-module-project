package com.memecommerce.user.port.usecase.general.common;

import lombok.Getter;

@Getter
public enum Outcome {
  OK("OK"),
  REDIRECT("REDIRECT"), BAD_REQUEST("BAD_REQUEST"),
  FORBIDDEN("FORBIDDEN"), NO_CONTENT("NO_CONTENT");

  private final String code;

  Outcome(String code){
    this.code = code;
  }
}
