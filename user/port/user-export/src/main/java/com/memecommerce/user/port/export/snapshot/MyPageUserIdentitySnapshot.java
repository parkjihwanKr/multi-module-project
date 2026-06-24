package com.memecommerce.user.port.export.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class MyPageUserIdentitySnapshot {
  private final String sub;
  private final String nickname;
  private final String role;
  private final String name;
  private final String phoneNumber;
  private final String email;
  private final String address;

  @Builder
  private MyPageUserIdentitySnapshot(
      String sub, String nickname, String role, String name,
      String phoneNumber, String email, String address) {
    this.sub = sub;
    this.nickname = nickname;
    this.role = role;
    this.name = name;
    this.phoneNumber = phoneNumber;
    this.email = email;
    this.address = address;
  }

  public static MyPageUserIdentitySnapshot of(
      String sub, String nickname, String role, String name,
      String phoneNumber, String email, String address) {
    return MyPageUserIdentitySnapshot.builder()
        .sub(sub)
        .nickname(nickname)
        .role(role)
        .name(name)
        .phoneNumber(phoneNumber)
        .email(email)
        .address(address)
        .build();
  }
}
