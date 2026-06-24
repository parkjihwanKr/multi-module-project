package com.memecommerce.user.contract.usecase.response;

import com.memecommerce.common.contract.pii.PiiMasker;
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

  public static PatchUserResponse of(
      String name, String gender, String nickname,
      String phoneNumber, String address, String email) {
    return PatchUserResponse.builder()
        .name(name)
        .gender(gender)
        .nickname(nickname)
        .phoneNumber(phoneNumber)
        .address(address)
        .email(email)
        .build();
  }
}
