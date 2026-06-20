package com.memecommerce.session.port.usecase.query;

import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetSessionQuery {
  private final String sessionId;
  private final String sessionType;

  @Builder
  private GetSessionQuery(String sessionId, String sessionType){
    requireNonBlank(sessionId, "sessionId");
    requireNonBlank(sessionType, "sessionType");

    this.sessionId = sessionId;
    this.sessionType = sessionType;
  }

  public static GetSessionQuery of(String sessionId, String sessionType){
    return GetSessionQuery.builder()
        .sessionId(sessionId)
        .sessionType(sessionType)
        .build();
  }

  private static void requireNonBlank(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
    }
  }
}
