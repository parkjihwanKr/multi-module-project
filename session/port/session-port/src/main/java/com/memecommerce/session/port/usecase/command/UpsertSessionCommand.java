package com.memecommerce.session.port.usecase.command;

import com.memecommerce.session.domain.entity.SessionType;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import lombok.Builder;
import lombok.Getter;

@Getter
public class UpsertSessionCommand {
  private final String sessionId;
  private final String sessionType;
  private final String userSub;
  private final String refreshToken;
  private final String role;
  private final String pubId;
  private final String nickname;
  private final long refreshTtl;

  @Builder
  private UpsertSessionCommand(
      String sessionId, String sessionType, String userSub, String refreshToken,
      String role, String pubId, String nickname, long refreshTtl){
    requireNonBlank(sessionType, "sessionType");
    requireNonBlank(userSub, "userSub");
    requireNonBlank(refreshToken, "refreshToken");
    requireNonBlank(role, "role");
    requireNonBlank(pubId, "pubId");
    requireNonBlank(nickname, "nickname");
    if (refreshTtl <= 0) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_REFRESH_TTL);
    }

    this.sessionId = sessionId;
    this.sessionType = sessionType;
    this.userSub = userSub;
    this.refreshToken = refreshToken;
    this.role = role;
    this.pubId = pubId;
    this.nickname = nickname;
    this.refreshTtl = refreshTtl;
  }

  public static UpsertSessionCommand of(
      String sessionId, String sessionType, String userSub, String refreshToken,
      String role, String pubId, String nickname, long refreshTtl){
    return UpsertSessionCommand.builder()
        .sessionId(sessionId)
        .sessionType(sessionType)
        .userSub(userSub)
        .refreshToken(refreshToken)
        .refreshTtl(refreshTtl)
        .build();
  }

  public static UpsertSessionCommand web(
      String userSub, String refreshToken, String role, String pubId, String nickname,
      long refreshTtl) {
    return UpsertSessionCommand.builder()
        .sessionType(SessionType.webCode())
        .userSub(userSub)
        .refreshToken(refreshToken)
        .role(role)
        .pubId(pubId)
        .nickname(nickname)
        .role(role)
        .pubId(pubId)
        .nickname(nickname)
        .refreshTtl(refreshTtl)
        .build();
  }

  private static void requireNonBlank(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
    }
  }
}
