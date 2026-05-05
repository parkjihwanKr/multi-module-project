package com.memecommerce.session.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class UpsertSessionCommand {
  private final String sessionId;
  private final String sessionType;
  private final String userSub;
  private final String refreshToken;
  private final long refreshTtl;

  @Builder
  private UpsertSessionCommand(
      String sessionId, String sessionType, String userSub, String refreshToken, long refreshTtl){
    this.sessionId = ValidationAssert.requireNonBlank("sessionId", sessionId);
    this.sessionType = ValidationAssert.requireNonBlank("sessionType", sessionType);
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.refreshToken = ValidationAssert.requireNonBlank("refreshToken", refreshToken);
    this.refreshTtl = refreshTtl;
  }

  public static UpsertSessionCommand of(
      String sessionId, String sessionType, String userSub, String refreshToken, long refreshTtl){
    return UpsertSessionCommand.builder()
        .sessionId(sessionId)
        .sessionType(sessionType)
        .userSub(userSub)
        .refreshToken(refreshToken)
        .refreshTtl(refreshTtl)
        .build();
  }
}
