package com.memecommerce.meme.domain.entity;

import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import java.util.Arrays;
import lombok.Getter;

public enum MemeStatus {
  REGISTERED("REGISTERED"),
  ACTIVE("ACTIVE"),
  CLOSED("CLOSED"),
  DELETED("DELETED");

  @Getter
  private final String code;

  MemeStatus(String code) {
    this.code = code;
  }

  public static MemeStatus fromCode(String code) {
    return Arrays.stream(values())
        .filter(it -> it.code.equals(code))
        .findFirst()
        .orElseThrow(() -> new MemeCustomException(
            MemeExceptionCode.UNKNOWN_STATUS, "Unknown MemeStatus code: " + code));
  }
}