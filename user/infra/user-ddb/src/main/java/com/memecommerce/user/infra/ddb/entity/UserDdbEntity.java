package com.memecommerce.user.infra.ddb.entity;

import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import com.memecommerce.user.domain.entity.Gender;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.infra.ddb.converter.GenderCodeConverter;
import com.memecommerce.user.infra.ddb.converter.RoleAuthorityConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

/**
 * DDB 유일성을 보장하는 키 등록은 불가능하다.
 *
 * 닉네임은 유일해야 하지만 DynamoDB Enhanced Client의 어노테이션만으로
 * 유니크 키 제약을 지정할 수 없으므로, 별도 조건식 또는 유니크 락 아이템으로 보장해야 한다.
 */
@DynamoDbImmutable(builder = UserDdbEntity.Builder.class)
public final class UserDdbEntity {

  private final String sub;
  private final String email;
  private final String ageGroup;
  private final Instant createdAt;
  private final Role role;

  private final String address;
  private final String id;
  private final String nickname;
  private final String name;
  private final Gender gender;
  private final String provider;
  private final String birthDate;
  private final String phoneNumber;
  private final Integer age;
  private final Instant lastLoginAt;
  private final String status;
  private final Instant updatedAt;
  private final String pubId;

  private final Long ver;
  private final boolean deleted;

  private UserDdbEntity(Builder builder) {
    this.sub = builder.sub;
    this.email = builder.email;
    this.ageGroup = builder.ageGroup;
    this.createdAt = builder.createdAt;
    this.role = builder.role;
    this.address = builder.address;
    this.id = builder.id;
    this.nickname = builder.nickname;
    this.name = builder.name;
    this.gender = builder.gender;
    this.provider = builder.provider;
    this.birthDate = builder.birthDate;
    this.phoneNumber = builder.phoneNumber;
    this.age = builder.age;
    this.lastLoginAt = builder.lastLoginAt;
    this.status = builder.status;
    this.updatedAt = builder.updatedAt;
    this.pubId = builder.pubId;
    this.ver = builder.ver;
    this.deleted = builder.deleted;
  }

  public static Builder builder() {
    return new Builder();
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("sub")
  public String getSub() {
    return sub;
  }

  @DynamoDbAttribute("email")
  @DynamoDbSecondaryPartitionKey(indexNames = "EmailIndex")
  public String getEmail() {
    return email;
  }

  @DynamoDbAttribute("ageGroup")
  @DynamoDbSecondarySortKey(indexNames = "EmailIndex")
  public String getAgeGroup() {
    return ageGroup;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = "RoleIndex")
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("role")
  @DynamoDbConvertedBy(RoleAuthorityConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = "RoleIndex")
  public Role getRole() {
    return role;
  }

  @DynamoDbAttribute("address")
  public String getAddress() {
    return address;
  }

  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("nickname")
  public String getNickname() {
    return nickname;
  }

  @DynamoDbAttribute("name")
  public String getName() {
    return name;
  }

  @DynamoDbAttribute("gender")
  @DynamoDbConvertedBy(GenderCodeConverter.class)
  public Gender getGender() {
    return gender;
  }

  @DynamoDbAttribute("provider")
  public String getProvider() {
    return provider;
  }

  @DynamoDbAttribute("birthDate")
  public String getBirthDate() {
    return birthDate;
  }

  @DynamoDbAttribute("phoneNumber")
  public String getPhoneNumber() {
    return phoneNumber;
  }

  @DynamoDbAttribute("age")
  public Integer getAge() {
    return age;
  }

  @DynamoDbAttribute("lastLoginAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getLastLoginAt() {
    return lastLoginAt;
  }

  @DynamoDbAttribute("status")
  public String getStatus() {
    return status;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("pubId")
  public String getPubId() {
    return pubId;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  @DynamoDbAttribute("deleted")
  public boolean isDeleted() {
    return deleted;
  }

  public static final class Builder {

    private String sub;
    private String email;
    private String ageGroup;
    private Instant createdAt;
    private Role role;

    private String address;
    private String id;
    private String nickname;
    private String name;
    private Gender gender;
    private String provider;
    private String birthDate;
    private String phoneNumber;
    private Integer age;
    private Instant lastLoginAt;
    private String status;
    private Instant updatedAt;
    private String pubId;

    private Long ver;
    private boolean deleted;

    public Builder() {}

    public Builder sub(String sub) {
      this.sub = sub;
      return this;
    }

    public Builder email(String email) {
      this.email = email;
      return this;
    }

    public Builder ageGroup(String ageGroup) {
      this.ageGroup = ageGroup;
      return this;
    }

    public Builder createdAt(Instant createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public Builder role(Role role) {
      this.role = role;
      return this;
    }

    public Builder address(String address) {
      this.address = address;
      return this;
    }

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder nickname(String nickname) {
      this.nickname = nickname;
      return this;
    }

    public Builder name(String name) {
      this.name = name;
      return this;
    }

    public Builder gender(Gender gender) {
      this.gender = gender;
      return this;
    }

    public Builder provider(String provider) {
      this.provider = provider;
      return this;
    }

    public Builder birthDate(String birthDate) {
      this.birthDate = birthDate;
      return this;
    }

    public Builder phoneNumber(String phoneNumber) {
      this.phoneNumber = phoneNumber;
      return this;
    }

    public Builder age(Integer age) {
      this.age = age;
      return this;
    }

    public Builder lastLoginAt(Instant lastLoginAt) {
      this.lastLoginAt = lastLoginAt;
      return this;
    }

    public Builder status(String status) {
      this.status = status;
      return this;
    }

    public Builder updatedAt(Instant updatedAt) {
      this.updatedAt = updatedAt;
      return this;
    }

    public Builder pubId(String pubId) {
      this.pubId = pubId;
      return this;
    }

    public Builder ver(Long ver) {
      this.ver = ver;
      return this;
    }

    public Builder deleted(boolean deleted) {
      this.deleted = deleted;
      return this;
    }

    public UserDdbEntity build() {
      return new UserDdbEntity(this);
    }
  }
}