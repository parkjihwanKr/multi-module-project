package com.memecommerce.domain.user.entity;

import com.memecommerce.global.common.CommonEntity;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@Getter
@DynamoDbBean
@Builder(toBuilder = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class User extends CommonEntity {

  @Getter(onMethod = @__({ @DynamoDbPartitionKey, @DynamoDbAttribute("userId") }))
  private String userId;        // PK

  @Getter(onMethod = @__({ @DynamoDbSortKey, @DynamoDbAttribute("dataType") }))
  private String dataType;      // SK

  // LSI sort key (RoleIndex)
  @Getter(onMethod = @__({ @DynamoDbSecondarySortKey(indexNames = "RoleIndex"), @DynamoDbAttribute("role") }))
  private String role;

  // LSI sort key (AgeGroupIndex)
  @Getter(onMethod = @__({ @DynamoDbSecondarySortKey(indexNames = "AgeGroupIndex"), @DynamoDbAttribute("ageGroup") }))
  private String ageGroup;

  @Getter(onMethod = @__({ @DynamoDbAttribute("name") }))
  private String name;

  @Getter(onMethod = @__({ @DynamoDbAttribute("provider") }))
  private String provider;

  @Getter(onMethod = @__({ @DynamoDbAttribute("providerUserId") }))
  private String providerUserId;

  @Getter(onMethod = @__({ @DynamoDbAttribute("birthDate") }))
  private String birthDate;

  @Getter(onMethod = @__({ @DynamoDbAttribute("phoneNumber") }))
  private String phoneNumber;

  @Getter(onMethod = @__({ @DynamoDbAttribute("age") }))
  private Integer age;

  @Getter(onMethod = @__({ @DynamoDbAttribute("lastLoginAt") }))
  private Instant lastLoginAt;

  @Getter(onMethod = @__({ @DynamoDbAttribute("status") }))
  private String status;

  @Getter(onMethod = @__({ @DynamoDbAttribute("email") }))
  private String email;

  public OpenIdProvider getProviderEnum() {
    return provider == null ? null : OpenIdProvider.fromString(provider);
  }
  public void setProviderEnum(OpenIdProvider providerEnum) {
    this.provider = providerEnum == null ? null : providerEnum.getProvider();
  }
}
