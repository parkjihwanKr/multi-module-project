package com.memecommerce.user.port.usecase.general.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefreshRequest {
  private final String sessionId;

  @Builder
  private RefreshRequest(String sessionId){
    this.sessionId = sessionId;
  }

}
