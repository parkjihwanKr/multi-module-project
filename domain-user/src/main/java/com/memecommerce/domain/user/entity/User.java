package com.memecommerce.domain.user.entity;

import com.memecommerce.global.common.CommonEntity;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@Setter
@DynamoDbBean
@Builder(toBuilder = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class User extends CommonEntity {

  private String userId;     // PK
  private String dataType;   // SK (싱글테이블에서 타입 구분자 등으로 사용, LSI 사용 가능하게 기본 SK 존재)
  private String role;       // LSI(RoleIndex)의 sort key
  private String address;    // LSI(AddressIndex)의 sort key

  private String name;
  private String provider;
  private String providerUserId;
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

  // Getter 설정
  @DynamoDbAttribute("name")
  public String getName() { return name; }

  @DynamoDbAttribute("provider")
  public String getProvider() { return provider; }

  @DynamoDbAttribute("providerUserId")
  public String getProviderUserId() { return providerUserId; }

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

  @DynamoDbAttribute("email")
  public String getEmail() { return email; }

  public OpenIdProvider getProviderEnum() {
    return provider == null ? null : OpenIdProvider.fromString(provider);
  }

  public void setProviderEnum(OpenIdProvider providerEnum) {
    this.provider = providerEnum == null ? null : providerEnum.getProvider();
  }
}
