package com.memecommerce.common.sessions.entity;

import java.time.Instant;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@Builder(toBuilder = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
@DynamoDbBean
public class Session {

  private String id;            // PK
  private String userSub;       // Cognito user_sub
  private String refreshToken;  // 암호화 저장
  private Instant createdAt;
  private Instant expiresAt;    // TTL 대상 컬럼

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("userSub")
  public String getUserSub() { return userSub; }

  @DynamoDbAttribute("refreshToken")
  public String getRefreshToken() { return refreshToken; }

  @DynamoDbAttribute("createdAt")
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("expiresAt")
  public Instant getExpiresAt() { return expiresAt; }

  /** TTL 계산용 헬퍼 */
  public int sessionTtlSec() {
    if (expiresAt == null) return 0;
    return (int) (expiresAt.getEpochSecond() - Instant.now().getEpochSecond());
  }
}
