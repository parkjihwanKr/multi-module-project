package com.memecommerce.session.domain.entity;

import java.time.Instant;

public final class Session {

  private final String userSub;
  private final SessionType sessionType;
  private final String sessionId;
  private final String refreshToken;
  private final String role;
  private final String pubId;
  private final String nickname;

  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant expiresAt;
  private final Long ttl;

  private Session(Builder builder) {
    this.userSub = builder.userSub;
    this.sessionType = builder.sessionType;
    this.sessionId = builder.sessionId;
    this.refreshToken = builder.refreshToken;
    this.role = builder.role;
    this.pubId = builder.pubId;
    this.nickname = builder.nickname;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
    this.expiresAt = builder.expiresAt;
    this.ttl = builder.ttl != null
        ? builder.ttl
        : buildTtl(builder.expiresAt);
  }

  private static Long buildTtl(Instant expiresAt) {
    if (expiresAt == null) {
      return null;
    }

    return expiresAt.getEpochSecond();
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getUserSub() {
    return userSub;
  }

  public SessionType getSessionType() {
    return sessionType;
  }

  public String getSessionId() {
    return sessionId;
  }

  public String getRefreshToken() {
    return refreshToken;
  }

  public String getRole() {
    return role;
  }

  public String getPubId() {
    return pubId;
  }

  public String getNickname() {
    return nickname;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  public Long getTtl() {
    return ttl;
  }

  public Builder toBuilder() {
    return builder()
        .userSub(userSub)
        .sessionType(sessionType)
        .sessionId(sessionId)
        .refreshToken(refreshToken)
        .role(role)
        .pubId(pubId)
        .nickname(nickname)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .expiresAt(expiresAt)
        .ttl(ttl);
  }

  public static final class Builder {
    private String userSub;
    private SessionType sessionType;
    private String sessionId;
    private String refreshToken;
    private String role;
    private String pubId;
    private String nickname;

    private Instant createdAt;
    private Instant updatedAt;
    private Instant expiresAt;
    private Long ttl;

    private Builder() {}

    public Builder userSub(String userSub) {
      this.userSub = userSub;
      return this;
    }

    public Builder sessionType(SessionType sessionType) {
      this.sessionType = sessionType;
      return this;
    }

    public Builder sessionId(String sessionId) {
      this.sessionId = sessionId;
      return this;
    }

    public Builder refreshToken(String refreshToken) {
      this.refreshToken = refreshToken;
      return this;
    }

    public Builder role(String role) {
      this.role = role;
      return this;
    }

    public Builder pubId(String pubId) {
      this.pubId = pubId;
      return this;
    }

    public Builder nickname(String nickname) {
      this.nickname = nickname;
      return this;
    }

    public Builder createdAt(Instant createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public Builder updatedAt(Instant updatedAt) {
      this.updatedAt = updatedAt;
      return this;
    }

    public Builder expiresAt(Instant expiresAt) {
      this.expiresAt = expiresAt;
      return this;
    }

    public Builder ttl(Long ttl) {
      this.ttl = ttl;
      return this;
    }

    public Session build() {
      return new Session(this);
    }
  }
}
