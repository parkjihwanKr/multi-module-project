package com.memecommerce.session.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetSessionQuery {
  private final String sessionId;
  private final String sessionType;

  @Builder
  private GetSessionQuery(String sessionId, String sessionType){
    ValidationAssert.requireNonBlank("sessionId", sessionId);
    ValidationAssert.requireNonBlank("sessionType", sessionType);

    this.sessionId = sessionId;
    this.sessionType = sessionType;
  }

  public static GetSessionQuery of(String sessionId, String sessionType){
    return GetSessionQuery.builder()
        .sessionId(sessionId)
        .sessionType(sessionType)
        .build();
  }
}
