package com.memecommerce.user.contract.usecase.response;

import com.memecommerce.common.contract.pii.PiiMasker;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetUserResponse {

  private final String name;
  private final String gender;
  private final String nickname;
  private final String phoneNumber;
  private final String address;
  private final String email;
  private final String role;

  @Builder
  private GetUserResponse(
      String name, String gender, String nickname, String phoneNumber,
      String address, String email, String role) {
    this.name = PiiMasker.maskName(name);
    this.gender = gender;
    this.nickname = nickname;
    this.phoneNumber = PiiMasker.maskPhoneNumber(phoneNumber);
    this.address = PiiMasker.maskAddress(address);
    this.email = PiiMasker.maskEmail(email);
    this.role = role;
  }

  public static GetUserResponse of(
      String name, String gender, String nickname,
      String phoneNumber, String address, String email, String role) {
    return GetUserResponse.builder()
        .name(name)
        .gender(gender)
        .nickname(nickname)
        .phoneNumber(phoneNumber)
        .address(address)
        .email(email)
        .role(role)
        .build();
  }

}
