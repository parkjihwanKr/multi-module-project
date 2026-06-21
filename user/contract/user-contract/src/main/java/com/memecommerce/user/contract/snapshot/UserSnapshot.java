package com.memecommerce.user.contract.snapshot;

import com.memecommerce.user.domain.entity.User;
import lombok.Getter;

@Getter
public class UserSnapshot {
  private final String id;
  private final String name;        // 실명 -> order : recipientName
  private final String nickname;    // 닉네임 -> 확장성을 염두해, 미리 필드 선언
  private final String address;
  private final String phoneNumber;
  
  public UserSnapshot(
      String id, String name, String nickname, String address, String phoneNumber){
    this.id = id;
    this.name = name;
    this.nickname = nickname;
    this.address = address;
    this.phoneNumber = phoneNumber;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static UserSnapshot of(
      String id, String name, String nickname, String address, String phoneNumber) {
    return new UserSnapshot(id, name, nickname, address, phoneNumber);
  }

  public static final class Builder {
    private String id;
    private String name;
    private String nickname;
    private String address;
    private String phoneNumber;

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder name(String name) {
      this.name = name;
      return this;
    }

    public Builder nickname(String nickname) {
      this.nickname = nickname;
      return this;
    }

    public Builder phoneNumber(String phoneNumber) {
      this.phoneNumber = phoneNumber;
      return this;
    }

    public Builder address(String address) {
      this.address = address;
      return this;
    }

    public UserSnapshot build() {
      return UserSnapshot.of(id, name, nickname, address, phoneNumber);
    }
  }

  public static UserSnapshot from(User user){
    return UserSnapshot.builder()
        .id(user.getId())
        .address(user.getAddress())
        .name(user.getName())
        .nickname(user.getNickname())
        .phoneNumber(user.getPhoneNumber())
        .build();
  }
}
