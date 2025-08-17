package com.memecommerce.domain.user.entity;

import com.memecommerce.global.common.CommonEntity;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@Getter
@Setter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
@DynamoDbBean
public class User extends CommonEntity {

  @Getter(onMethod_ = { @DynamoDbPartitionKey, @DynamoDbAttribute("userId") })
  private String userId;

  @Getter(onMethod_ = { @DynamoDbSortKey, @DynamoDbAttribute("dataType") })
  private String dataType;

  // LSI sort key (RoleIndex)
  @Getter(onMethod_ = { @DynamoDbSecondarySortKey(indexNames = "RoleIndex"), @DynamoDbAttribute("role") })
  private String role;

  // LSI sort key (AgeGroupIndex)
  @Getter(onMethod_ = { @DynamoDbSecondarySortKey(indexNames = "AgeGroupIndex"), @DynamoDbAttribute("ageGroup") })
  private String ageGroup;

  @Getter(onMethod_ = { @DynamoDbAttribute("name") })
  private String name;

  @Getter(onMethod_ = { @DynamoDbAttribute("provider") })
  private String provider;

  @Getter(onMethod_ = { @DynamoDbAttribute("providerUserId") })
  private String providerUserId;

  @Getter(onMethod_ = { @DynamoDbAttribute("birthDate") })
  private String birthDate;

  @Getter(onMethod_ = { @DynamoDbAttribute("phoneNumber") })
  private String phoneNumber;

  @Getter(onMethod_ = { @DynamoDbAttribute("age") })
  private Integer age;

  @Getter(onMethod_ = { @DynamoDbAttribute("lastLoginAt") })
  private Instant lastLoginAt;

  @Getter(onMethod_ = { @DynamoDbAttribute("status") })
  private String status;

  @Getter(onMethod_ = { @DynamoDbAttribute("email") })
  private String email;

  public OpenIdProvider getProviderEnum() {
    return provider == null ? null : OpenIdProvider.fromString(provider);
  }

  public void setProviderEnum(OpenIdProvider providerEnum) {
    this.provider = providerEnum == null ? null : providerEnum.getProvider();
  }
}
