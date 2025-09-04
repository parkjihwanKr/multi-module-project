package com.memecommerce.user.infra.item;

import com.memecommerce.user.domain.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

// 저장, 수정 시에 User 엔티티의 모든 필드를 저장, 수정하는 것이 아니기에,
// 개인적인 판단으로는 Item이라는 DTO와 같은 역할로 부분 수정을 할 수 있는게 더 적절함.

@DynamoDbBean
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class UserItem {
  private String sub;   // PK
  private Role role;    // SK
  @Getter
  private String email;
  @Getter
  private String name;
  @Getter
  private String phone;
  @Getter
  private Long lastLoginAt;
  @Getter
  private String id;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("sub")
  public String getSub(){ return sub; }

  @DynamoDbSortKey
  @DynamoDbAttribute("role")
  public Role getRole(){ return role; }

  public void setLastLoginAt(Long at) {
    this.lastLoginAt = at;
  }
}
