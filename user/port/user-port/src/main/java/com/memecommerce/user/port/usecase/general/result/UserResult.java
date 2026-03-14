package com.memecommerce.user.port.usecase.general.result;

import com.memecommerce.common.web.pii.PiiMasker;
import com.memecommerce.user.domain.entity.User;
import lombok.Builder;
import lombok.Getter;

@Getter
public class UserResult {

  private final String name;
  private final String nickname;
  private final String phoneNumber;
  private final String address;
  private final String email;

  @Builder
  private UserResult(
      String name, String nickname, String phoneNumber,
      String address, String email) {
    this.name = PiiMasker.maskName(name);
    this.nickname = nickname;
    this.phoneNumber = PiiMasker.maskPhoneNumber(phoneNumber);
    this.address = PiiMasker.maskAddress(address);
    this.email = PiiMasker.maskEmail(email);
  }

  public static UserResult from(User user) {
    return UserResult.builder()
        .name(user.getName())
        .nickname(user.getNickname())
        .phoneNumber(user.getPhoneNumber())
        .address(user.getAddress())
        .email(user.getEmail())
        .build();
  }
}