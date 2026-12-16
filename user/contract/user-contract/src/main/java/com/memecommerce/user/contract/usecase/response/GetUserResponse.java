package com.memecommerce.user.contract.usecase.response;

import com.memecommerce.common.contract.pii.PiiMasker;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetUserResponse {

  private final String id;
  private final String name;
  private final String gender;
  private final String nickname;
  private final String phoneNumber;
  private final String address;
  private final String email;
  private final String role;

  @Builder
  private GetUserResponse(
      String id, String name, String gender, String nickname, String phoneNumber,
      String address, String email, String role) {
    this.id = id;
    this.name = PiiMasker.maskName(name);
    this.gender = gender;
    this.nickname = nickname;
    this.phoneNumber = PiiMasker.maskPhoneNumber(phoneNumber);
    this.address = PiiMasker.maskAddress(address);
    this.email = PiiMasker.maskEmail(email);
    this.role = role;
  }

  public static GetUserResponse of(
      String id, String name, String gender, String nickname,
      String phoneNumber, String address, String email, String role) {
    return GetUserResponse.builder()
        .id(id)
        .name(name)
        .gender(gender)
        .nickname(nickname)
        .phoneNumber(phoneNumber)
        .address(address)
        .email(email)
        .role(role)
        .build();
  }

  public static GetUserResponse of(
      String name, String gender, String nickname,
      String phoneNumber, String address, String email, String role) {
    return of(null, name, gender, nickname, phoneNumber, address, email, role);
  }

}
