package com.memecommerce.user.infra.item;

import com.memecommerce.user.domain.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbBean
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserItem {
  private String sub;         // PK
  private String email;       // GSI EmailIndex PK
  private String ageGroup;    // GSI EmailIndex SK
  private Role role;          // GSI RoleIndex PK
  private Long createdAt;     // GSI RoleIndex SK (epoch ms 권장)
  private String name;
  private String phone;
  private Long lastLoginAt;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("sub")
  public String getSub() { return sub; }
  public void setSub(String sub) { this.sub = sub; }
  @DynamoDbAttribute("email")
  public String getEmail() { return email; }
  @DynamoDbAttribute("ageGroup")
  public String getAgeGroup() { return ageGroup; }
  @DynamoDbAttribute("role")
  public Role getRole() { return role; }
  @DynamoDbAttribute("createdAt")
  public Long getCreatedAt() { return createdAt; }
  @DynamoDbAttribute("name")
  public String getName() { return name; }
  @DynamoDbAttribute("phone")
  public String getPhone() { return phone; }
  @DynamoDbAttribute("lastLoginAt")
  public Long getLastLoginAt() { return lastLoginAt; }
  public void setLastLoginAt(Long at) { this.lastLoginAt = at; }
}
