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
  public void setEmail(String email) { this.email = email; }

  @DynamoDbAttribute("ageGroup")
  public String getAgeGroup() { return ageGroup; }
  public void setAgeGroup(String ageGroup) { this.ageGroup = ageGroup; }

  @DynamoDbAttribute("role")
  public String getRole() { return role.getAuthority(); }
  public void setRole(String role) { this.role = Role.fromAuthority(role); }

  @DynamoDbAttribute("createdAt")
  public Long getCreatedAt() { return createdAt; }
  public void setCreatedAt(Long createdAt) { this.createdAt = createdAt; }

  @DynamoDbAttribute("name")
  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  @DynamoDbAttribute("phone")
  public String getPhone() { return phone; }
  public void setPhone(String phone) { this.phone = phone; }

  @DynamoDbAttribute("lastLoginAt")
  public Long getLastLoginAt() { return lastLoginAt; }
  public void setLastLoginAt(Long at) { this.lastLoginAt = at; }
}
