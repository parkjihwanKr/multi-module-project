package com.memecommerce.session.port.usecase.command;

import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteSessionCommand {
  private final String sub;
  private final String sessionType;

  @Builder
  private DeleteSessionCommand(String sub, String sessionType){
    requireNonBlank(sub, "sub");
    requireNonBlank(sessionType, "sessionType");

    this.sub = sub;
    this.sessionType = sessionType;
  }

  public static DeleteSessionCommand of(String sub, String sessionType){
    return DeleteSessionCommand.builder()
        .sub(sub)
        .sessionType(sessionType)
        .build();
  }

  private static void requireNonBlank(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
    }
  }
}
