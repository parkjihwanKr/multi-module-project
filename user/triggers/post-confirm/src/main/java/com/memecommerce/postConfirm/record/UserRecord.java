package com.memecommerce.postConfirm.record;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbBean
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class UserRecord {
  private String sub;                 // PK
  private String role;                // SK
  private String email;
  private String provider;
  private String id;
  private String phoneNumber;

  private Long createdAtEpochSec;
  private Long lastLoginAt;
  private Long updatedAt;
  private String pubId;
  private Long ver;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("sub")
  public String getSub() { return sub; }
  public void setSub(String sub) { this.sub = sub; }

  @DynamoDbAttribute("role")
  public String getRole() { return role; }
  public void setRole(String role) { this.role = role; }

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

  @DynamoDbAttribute("id")
  public String getId() { return id; }
  public void setId(String id) { this.id = id; }

  @DynamoDbAttribute("lastLoginAt")
  public Long getLastLoginAt() { return lastLoginAt; }
  public void setLastLoginAt(Long lastLoginAt) { this.lastLoginAt = lastLoginAt; }

  @DynamoDbVersionAttribute
  public Long getVer(){
    return this.ver;
  }

  public void setVer(Long ver){
    this.ver = ver;
  }

  @DynamoDbAttribute("pubId")
  public String getPubId(){
    return this.pubId;
  }

  public void sePubId(String pubId){
    this.pubId = pubId;
  }
}