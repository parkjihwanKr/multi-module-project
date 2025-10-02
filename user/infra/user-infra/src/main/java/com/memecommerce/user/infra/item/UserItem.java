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
  private String email;
  private String ageGroup;
  private Role role;
  private Long createdAt;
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
  public String getRole() { return role != null ? role.getAuthority() : null; }
  public void setRole(String role) {
    this.role = (role == null || role.isBlank()) ? null : Role.fromAuthority(role);
  }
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
