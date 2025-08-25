package com.memecommerce.common.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

@Getter
@DynamoDbBean
@NoArgsConstructor
@AllArgsConstructor
public class CommonEntity {
  private Instant createdAt;
  private Instant modifiedAt;

  // #3 루트 셋업 테스트
  @DynamoDbAttribute("createdAt")
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("modifiedAt")
  public Instant getModifiedAt() {
    return modifiedAt;
  }
}
