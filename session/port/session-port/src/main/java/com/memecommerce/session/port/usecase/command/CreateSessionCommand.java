package com.memecommerce.session.port.usecase.command;

import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateSessionCommand {
  private final String sub;
  private final String refreshToken;
  private final long refreshTtlSec;

  @Builder
  private CreateSessionCommand(
      String sub, String refreshToken, long refreshTtlSec){
    requireNonBlank(sub, "sub");
    requireNonBlank(refreshToken, "refreshToken");
    if (refreshTtlSec <= 0) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_REFRESH_TTL);
    }

    this.sub = sub;
    this.refreshToken = refreshToken;
    this.refreshTtlSec = refreshTtlSec;
  }

  public static CreateSessionCommand of(
      String sub, String refreshToken, long refreshTtlSec){
    return CreateSessionCommand.builder()
        .sub(sub)
        .refreshToken(refreshToken)
        .refreshTtlSec(refreshTtlSec)
        .build();
  }

  private static void requireNonBlank(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
    }
  }
}
