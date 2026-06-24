package com.memecomerce.session.infra.entity;

import com.memecomerce.session.infra.converter.SessionTypeConverter;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import com.memecommerce.session.domain.entity.SessionType;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@DynamoDbImmutable(builder = SessionDdbEntity.Builder.class)
public final class SessionDdbEntity {

  private final String userSub;
  private final SessionType sessionType;
  private final String sessionId;
  private final String refreshToken;

  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant expiresAt;
  private final Long ttl;

  private SessionDdbEntity(Builder builder) {
    this.userSub = builder.userSub;
    this.sessionType = builder.sessionType;
    this.sessionId = builder.sessionId;
    this.refreshToken = builder.refreshToken;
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

  @DynamoDbPartitionKey
  @DynamoDbAttribute("userSub")
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbSortKey
  @DynamoDbAttribute("sessionType")
  @DynamoDbConvertedBy(SessionTypeConverter.class)
  public SessionType getSessionType() {
    return sessionType;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = "sessionId-index")
  @DynamoDbAttribute("sessionId")
  public String getSessionId() {
    return sessionId;
  }

  @DynamoDbAttribute("refreshToken")
  public String getRefreshToken() {
    return refreshToken;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("expiresAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getExpiresAt() {
    return expiresAt;
  }

  @DynamoDbAttribute("ttl")
  public Long getTtl() {
    return ttl;
  }

  public static final class Builder {
    private String userSub;
    private SessionType sessionType;
    private String sessionId;
    private String refreshToken;

    private Instant createdAt;
    private Instant updatedAt;
    private Instant expiresAt;
    private Long ttl;

    public Builder() {}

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

    public SessionDdbEntity build() {
      return new SessionDdbEntity(this);
    }
  }
}