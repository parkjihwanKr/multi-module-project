package com.memecommerce.common.sessions.entity;

import java.time.Instant;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

@Builder(toBuilder = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class SessionDto {
  private String userSub;       // PK
  private String sessionType;   // SK
  private String sessionId;     // GSI
  private String refreshToken;  // 암호화 저장
  private Instant createdAt;
  private Instant updatedAt;
  private Instant expiresAt;    // TTL 기준

  public String getUserSub() { return userSub; }
  public String getSessionId() { return sessionId; }
  public String getRefreshToken() { return refreshToken; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
  public Instant getExpiresAt() { return expiresAt; }

  /** 남겨두고 싶으면 유지: 현재 시간 기준 TTL(sec) 계산 */
  public int sessionTtlSec() {
    if (expiresAt == null) return 0;
    return (int) (expiresAt.getEpochSecond() - Instant.now().getEpochSecond());
  }
}
