package com.memecommerce.common.sessions.entity;

import java.time.Instant;
import java.util.Objects;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

@DynamoDbBean
public class SessionRecord {
  private String userSub;       // PK
  private String sessionId;
  private String refreshToken;  // 저장 시 암호화/해시 권장
  private long createdAt;       // epoch seconds
  private long updatedAt;       // epoch seconds
  private long expiresAt;       // epoch seconds
  private long ttl;             // == expiresAt (DynamoDB TTL 속성)

  public SessionRecord() {}

  public SessionRecord(String userSub, String sessionId, String refreshToken,
      long createdAt, long updatedAt, long expiresAt, long ttl) {
    this.userSub = userSub;
    this.sessionId = sessionId;
    this.refreshToken = refreshToken;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.expiresAt = expiresAt;
    this.ttl = ttl;
  }

  public static SessionRecord of(String userSub, String sessionId, String refreshToken,
      Instant createdAt, Instant updatedAt, Instant expiresAt) {
    Objects.requireNonNull(userSub, "userSub");
    Objects.requireNonNull(sessionId, "sessionId");
    Objects.requireNonNull(refreshToken, "refreshToken");
    Objects.requireNonNull(createdAt, "createdAt");
    Objects.requireNonNull(updatedAt, "updatedAt");
    Objects.requireNonNull(expiresAt, "expiresAt");

    long c = createdAt.getEpochSecond();
    long u = updatedAt.getEpochSecond();
    long e = expiresAt.getEpochSecond();
    return new SessionRecord(userSub, sessionId, refreshToken, c, u, e, e);
  }

  // getters / setters (생략 없이 모두 작성)
  public String getUserSub() { return userSub; }
  public void setUserSub(String userSub) { this.userSub = userSub; }
  public String getSessionId() { return sessionId; }
  public void setSessionId(String sessionId) { this.sessionId = sessionId; }
  public String getRefreshToken() { return refreshToken; }
  public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
  public long getCreatedAt() { return createdAt; }
  public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
  public long getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
  public long getExpiresAt() { return expiresAt; }
  public void setExpiresAt(long expiresAt) { this.expiresAt = expiresAt; }
  public long getTtl() { return ttl; }
  public void setTtl(long ttl) { this.ttl = ttl; }

  @Override public String toString() {
    return "SessionRecord{" +
        "userSub='" + userSub + '\'' +
        ", sessionId='" + sessionId + '\'' +
        ", createdAt=" + createdAt +
        ", updatedAt=" + updatedAt +
        ", expiresAt=" + expiresAt +
        ", ttl=" + ttl +
        '}';
  }
}
