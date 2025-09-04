package com.memecommerce.user.domain.entity;

import com.memecommerce.common.entity.CommonEntity;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbIgnore;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@Getter
@Builder(toBuilder = true)
@DynamoDbImmutable(builder = User.UserBuilder.class)
public final class User extends CommonEntity {

  private String sub;
  private Role role;       // SK (싱글테이블에서 타입 구분자 등으로 사용, LSI 사용 가능하게 기본 SK 존재)
  private String address;    // LSI(AddressIndex)의 sort key
  private String id;         // LSI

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
  @DynamoDbAttribute("sub")
  public String getSub() { return sub; }

  @DynamoDbSortKey
  @DynamoDbAttribute("role")
  @DynamoDbConvertedBy(RoleAuthorityConverter.class)
  public Role getRole() { return role; }

  @DynamoDbSecondarySortKey(indexNames = "AddressIndex")
  @DynamoDbAttribute("address")
  public String getAddress() { return address; }

  @DynamoDbSecondarySortKey(indexNames = "userIdIndex")
  @DynamoDbAttribute("id")
  public String getId() { return id; }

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
