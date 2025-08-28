package com.memecommerce.postConfirm.record;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@DynamoDbBean
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class UserRecord {
  private String userId;              // PK
  private String email;
  private String dataType;
  private String provider;
  private String sub;
  private String role;
  private long createdAtEpochSec;
  private long lastLoginAt;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("userId")
  public String getUserId() { return userId; }
  public void setUserId(String userId) { this.userId = userId; }

  @DynamoDbSortKey
  @DynamoDbAttribute("dataType")
  public String getDataType() { return dataType; }
  public void setDataType(String v) { this.dataType = v; }

  @DynamoDbAttribute("email")
  public String getEmail() { return email; }
  public void setEmail(String email) {
    this.email = email;
  }

  @DynamoDbAttribute("provider")
  public String getProvider() { return provider; }

  public void setProvider(String provider) {
    this.provider = provider;
  }

  @DynamoDbAttribute("createdAt")
  public long getCreatedAtEpochSec() { return createdAtEpochSec; }
  public void setCreatedAtEpochSec(long createdAtEpochSec) {
    this.createdAtEpochSec = createdAtEpochSec;
  }

  @DynamoDbAttribute("sub")
  public String getSub() { return sub; }
  public void setSub(String sub) { this.sub = sub; }

  @DynamoDbAttribute("role")
  public String getRole() { return role; }
  public void setRole(String role) { this.role = role; }

  @DynamoDbAttribute("lastLoginAt")
  public long getLastLoginAt() { return lastLoginAt; }
  public void setLastLoginAt(long lastLoginAt) { this.lastLoginAt = lastLoginAt; }
}