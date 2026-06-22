package com.memecommerce.user.contract.usecase.response;

import com.memecommerce.common.web.pii.PiiMasker;
import com.memecommerce.user.domain.entity.User;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchUserResponse {

  private final String name;
  private final String gender;
  private final String nickname;
  private final String phoneNumber;
  private final String address;
  private final String email;

  @Builder
  private PatchUserResponse(
      String name,
      String gender,
      String nickname,
      String phoneNumber,
      String address,
      String email) {
    this.name = PiiMasker.maskName(name);
    this.gender = gender;
    this.nickname = nickname;
    this.phoneNumber = PiiMasker.maskPhoneNumber(phoneNumber);
    this.address = PiiMasker.maskAddress(address);
    this.email = PiiMasker.maskEmail(email);
  }

  public static PatchUserResponse from(User user) {
    return PatchUserResponse.builder()
        .name(user.getName())
        .gender(user.getGender() == null ? null : user.getGender().getCode())
        .nickname(user.getNickname())
        .phoneNumber(user.getPhoneNumber())
        .address(user.getAddress())
        .email(user.getEmail())
        .build();
  }
}
