package com.memecommerce.user.domain.entity;

import java.time.Instant;

// 테스트2
public final class User {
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

  private User(Builder builder) {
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

  public String getSub() {
    return sub;
  }

  public String getEmail() {
    return email;
  }

  public String getAgeGroup() {
    return ageGroup;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Role getRole() {
    return role;
  }

  public String getAddress() {
    return address;
  }

  public String getId() {
    return id;
  }

  public String getNickname() {
    return nickname;
  }

  public String getName() {
    return name;
  }

  public Gender getGender() {
    return gender;
  }

  public String getProvider() {
    return provider;
  }

  public String getBirthDate() {
    return birthDate;
  }

  public String getPhoneNumber() {
    return phoneNumber;
  }

  public Integer getAge() {
    return age;
  }

  public Instant getLastLoginAt() {
    return lastLoginAt;
  }

  public String getStatus() {
    return status;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public String getPubId() {
    return pubId;
  }

  public Long getVer() {
    return ver;
  }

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

    private Builder() {}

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

    public User build() {
      return new User(this);
    }
  }
}