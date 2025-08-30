package com.memecommerce.common.sessions.entity;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.*;

@DynamoDbBean
public class Session {
  private String userSub;     // PK
  private String sessionId;   // SK
  private String refreshToken;
  private Long createdAt;     // epoch seconds
  private Long updatedAt;     // epoch seconds
  private Long expiresAt;     // epoch seconds
  private Long ttl;           // == expiresAt (DynamoDB TTL 속성)

  public Session() {}

  // ---- PK/SK ----
  @DynamoDbPartitionKey
  @DynamoDbAttribute("userSub")
  public String getUserSub() { return userSub; }
  public void setUserSub(String v) { this.userSub = v; }

  @DynamoDbSortKey
  @DynamoDbAttribute("sessionId")
  public String getSessionId() { return sessionId; }
  public void setSessionId(String v) { this.sessionId = v; }

  // ---- Attributes ----
  @DynamoDbAttribute("refreshToken")
  public String getRefreshToken() { return refreshToken; }
  public void setRefreshToken(String v) { this.refreshToken = v; }

  @DynamoDbAttribute("createdAt")
  public Long getCreatedAt() { return createdAt; }
  public void setCreatedAt(Long v) { this.createdAt = v; }

  @DynamoDbAttribute("updatedAt")
  public Long getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(Long v) { this.updatedAt = v; }

  @DynamoDbAttribute("expiresAt")
  public Long getExpiresAt() { return expiresAt; }
  public void setExpiresAt(Long v) { this.expiresAt = v; }

  @DynamoDbAttribute("ttl")
  public Long getTtl() { return ttl; }
  public void setTtl(Long v) { this.ttl = v; }
}
