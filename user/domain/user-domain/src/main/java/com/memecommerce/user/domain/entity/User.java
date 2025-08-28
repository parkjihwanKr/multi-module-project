package com.memecommerce.user.domain.entity;

import com.memecommerce.common.entity.CommonEntity;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbIgnore;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@Getter
@Builder(toBuilder = true)
@DynamoDbImmutable(builder = User.UserBuilder.class)
public final class User extends CommonEntity {

  private String userId;     // PK
  private String dataType;   // SK (싱글테이블에서 타입 구분자 등으로 사용, LSI 사용 가능하게 기본 SK 존재)
  private String role;       // LSI(RoleIndex)의 sort key
  private String address;    // LSI(AddressIndex)의 sort key
  private String sub;        // GSI(단독)

  private String name;
  private String provider;
  private String birthDate;
  private String phoneNumber;
  private Integer age;
  private String ageGroup;
  private Instant lastLoginAt;
  private String status;
  private String email;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("userId")
  public String getUserId() { return userId; }

  @DynamoDbSortKey
  @DynamoDbAttribute("dataType")
  public String getDataType() { return dataType; }

  @DynamoDbSecondarySortKey(indexNames = "RoleIndex")
  @DynamoDbAttribute("role")
  public String getRole() { return role; }

  @DynamoDbSecondarySortKey(indexNames = "AddressIndex")
  @DynamoDbAttribute("address")
  public String getAddress() { return address; }

  // GSI 설정
  @DynamoDbAttribute("sub")
  @DynamoDbSecondaryPartitionKey(indexNames = "sub")
  public String getSub() { return sub; }

  @DynamoDbAttribute("email")
  public String getEmail() { return email; }

  // Getter 설정
  // #1 루트 셋업 테스트
  @DynamoDbAttribute("name")
  public String getName() { return name; }

  @DynamoDbAttribute("provider")
  public String getProvider() { return provider; }

  @DynamoDbAttribute("birthDate")
  public String getBirthDate() { return birthDate; }

  @DynamoDbAttribute("phoneNumber")
  public String getPhoneNumber() { return phoneNumber; }

  @DynamoDbAttribute("age")
  public Integer getAge() { return age; }

  @DynamoDbAttribute("lastLoginAt")
  public Instant getLastLoginAt() { return lastLoginAt; }

  @DynamoDbAttribute("status")
  public String getStatus() { return status; }

  @DynamoDbIgnore
  public OpenIdProvider getProviderEnum() {
    return provider == null ? null : OpenIdProvider.fromString(provider);
  }

  public void setProviderEnum(OpenIdProvider providerEnum) {
    this.provider = providerEnum == null ? null : providerEnum.getProvider();
  }

  @Override
  @DynamoDbIgnore
  public Instant getCreatedAt() { return super.getCreatedAt(); }

  @Override
  @DynamoDbIgnore
  public Instant getModifiedAt() { return super.getModifiedAt(); }
}
