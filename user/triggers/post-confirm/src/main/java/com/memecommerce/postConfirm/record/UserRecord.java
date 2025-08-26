package com.memecommerce.postConfirm.record;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbBean
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class UserRecord {
  private String userId;              // PK
  private String email;
  private String phoneNumber;
  private String name;
  private String provider;
  private long createdAtEpochSec;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("userId")
  public String getUserId() { return userId; }
  public void setUserId(String userId) { this.userId = userId; }

  @DynamoDbAttribute("email")
  public String getEmail() { return email; }
  public void setEmail(String email) { this.email = email; }

  @DynamoDbAttribute("phoneNumber")
  public String getPhoneNumber() { return phoneNumber; }
  public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

  @DynamoDbAttribute("name")
  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  @DynamoDbAttribute("provider")
  public String getProvider() { return provider; }
  public void setProvider(String provider) { this.provider = provider; }

  @DynamoDbAttribute("createdAt")
  public long getCreatedAtEpochSec() { return createdAtEpochSec; }
  public void setCreatedAtEpochSec(long createdAtEpochSec) { this.createdAtEpochSec = createdAtEpochSec; }
}