package com.memecommerce.user.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

/** DDB 유일성을 보장하는 키 등록이 불가능
 * 닉네임은 유일성을 보장 받아야하지만, 이를 유니크 키로 지정할 수 있는 어노테이션이 존재하지 않음.
 *
 * */
@Getter
@Builder(toBuilder = true)
@DynamoDbBean
@DynamoDbImmutable(builder = User.UserBuilder.class)
public final class User {

  private String sub;        // 단일 PK
  private String email;      // GSI 인덱스 1
  private String ageGroup;   // GSI 인덱스 1
  private Instant createdAt; // GSI 인덱스 2
  private Role role;         // GSI 인덱스 2

  private String address;
  private String id;
  private String nickname;   // 닉네임
  private String name;       // 실명
  private Gender gender;
  private String provider;
  private String birthDate;
  private String phoneNumber;
  private Integer age;
  private Instant lastLoginAt;
  private String status;
  private Instant updatedAt;
  private String pubId;

  // 낙관적 잠금
  private Long ver;
  private boolean deleted;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("sub")
  public String getSub() { return sub; }

  // GSI 파티션 키: role / 정렬 키: createdAt
  @DynamoDbAttribute("role")
  @DynamoDbConvertedBy(RoleAuthorityConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = "RoleIndex")
  public Role getRole() { return role; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = "RoleIndex")
  public Instant getCreatedAt() {
    return createdAt;
  }

  // GSI 파티션 키: email / 정렬 키: ageGroup
  @DynamoDbAttribute("email")
  @DynamoDbSecondaryPartitionKey(indexNames = "EmailIndex")
  public String getEmail() {
    return email;
  }

  @DynamoDbAttribute("lastLoginAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getLastLoginAt() {
    return lastLoginAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("ageGroup")
  @DynamoDbSecondarySortKey(indexNames = "EmailIndex")
  public String getAgeGroup() {
    return ageGroup;
  }

  // 접근자 설정
  // #1 루트 셋업 테스트
  @DynamoDbAttribute("name")
  public String getName() {
    return name;
  }

  @DynamoDbAttribute("phoneNumber")
  public String getPhoneNumber() {
    return phoneNumber;
  }

  @DynamoDbAttribute("gender")
  @DynamoDbConvertedBy(GenderCodeConverter.class)
  public Gender getGender() {
    return gender;
  }

  @DynamoDbVersionAttribute
  public Long getVer(){
    return this.ver;
  }

  @DynamoDbAttribute("pubId")
  public String getPubId() {
    return pubId;
  }

  @DynamoDbAttribute("deleted")
  public boolean isDeleted() {
    return deleted;
  }
}
