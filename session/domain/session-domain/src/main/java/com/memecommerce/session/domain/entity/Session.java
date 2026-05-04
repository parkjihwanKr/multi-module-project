package com.memecommerce.session.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@AllArgsConstructor
@DynamoDbImmutable(builder = Session.Builder.class)
public final class Session {

  private final String userSub;     // PK
  private final SessionType sessionType; // SK
  private final String sessionId;   // GSI (sessionId-index)
  private final String refreshToken;


  private final Instant createdAt;  // Instant
  private final Instant updatedAt;  // Instant
  private final Instant expiresAt;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("userSub")
  public String getUserSub() { return userSub; }

  @DynamoDbSortKey
  @DynamoDbAttribute("sessionType")
  @DynamoDbConvertedBy(SessionTypeConverter.class)
  public SessionType getSessionType() { return sessionType; }

  @DynamoDbSecondaryPartitionKey(indexNames = "sessionId-index")
  @DynamoDbAttribute("sessionId")
  public String getSessionId() { return sessionId; }

  @DynamoDbAttribute("refreshToken")
  public String getRefreshToken() { return refreshToken; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbAttribute("expiresAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getExpiresAt() { return expiresAt; }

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
    public static Builder builder() { return new Builder(); }

    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder sessionType(SessionType v) { this.sessionType = v; return this; }
    public Builder sessionId(String v) { this.sessionId = v; return this; }
    public Builder refreshToken(String v) { this.refreshToken = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder expiresAt(Instant v) { this.expiresAt = v; return this; }
    public Builder ttl(Long v) { this.ttl = v; return this; }

    public Session build() {
      // ttl 정책: ttl이 비어있으면 expiresAt로 자동 계산(초)
      Long computedTtl = this.ttl;
      if (computedTtl == null && this.expiresAt != null) {
        computedTtl = this.expiresAt.getEpochSecond();
      }

      return new Session(
          userSub,
          sessionType,
          sessionId,
          refreshToken,
          createdAt,
          updatedAt,
          expiresAt
      );
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
        .userSub(userSub)
        .sessionType(sessionType)
        .sessionId(sessionId)
        .refreshToken(refreshToken)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .expiresAt(expiresAt);
  }
}