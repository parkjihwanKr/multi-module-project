package com.memecommerce.session.domain.entity;

import java.util.Arrays;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import lombok.Getter;

@Getter
public enum SessionType {
  WEB("WEB_PREFIX"),
  MOBILE("MOBILE_PREFIX");

  private final String code;

  SessionType(String code) {
    this.code = code;
  }

  public static SessionType from(String code) {
    return fromCode(code);
  }

  public static SessionType fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "sessionType");
    }

    return Arrays.stream(values())
        .filter(type -> type.code.equals(code) || type.name().equalsIgnoreCase(code))
        .findFirst()
        .orElseThrow(
            () -> new SessionCustomException(SessionExceptionCode.INVALID_SESSION_TYPE, code));
  }

  public static String webCode() {
    return WEB.code;
  }
}
