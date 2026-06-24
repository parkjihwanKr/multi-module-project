package com.memecommerce.user.port.export.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class UserSnapshot {
  private final String id;
  private final String name;        // 실명 -> order : recipientName
  private final String nickname;    // 닉네임 -> 확장성을 염두해, 미리 필드 선언
  private final String address;
  private final String phoneNumber;

  @Builder
  private UserSnapshot(
      String id, String name, String nickname, String address, String phoneNumber){
    this.id = id;
    this.name = name;
    this.nickname = nickname;
    this.address = address;
    this.phoneNumber = phoneNumber;
  }

  public static UserSnapshot of(
      String id, String address, String name, String nickname, String phoneNumber){
    return UserSnapshot.builder()
        .id(id)
        .address(address)
        .name(name)
        .nickname(nickname)
        .phoneNumber(phoneNumber)
        .build();
  }
}
