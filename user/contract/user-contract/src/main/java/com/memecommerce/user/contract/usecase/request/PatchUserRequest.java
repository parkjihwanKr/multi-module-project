package com.memecommerce.user.contract.usecase.request;

import com.memecommerce.user.contract.validator.UserInputValidator;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchUserRequest {

  private final String sub;
  private final String name;
  private final String gender;
  private final String nickname;
  private final String phoneNumber;
  private final String address;
  private final String email;

  @Builder
  private PatchUserRequest(
      String sub, String name, String gender, String nickname,
      String phoneNumber, String address, String email) {
    this.sub = UserInputValidator.normalizeRequiredSub(sub);
    this.name = UserInputValidator.normalizeNullableName(name);
    this.gender = UserInputValidator.normalizeNullableGender(gender);
    this.nickname = UserInputValidator.normalizeNullableNickname(nickname);
    this.phoneNumber = UserInputValidator.normalizeNullablePhoneNumber(phoneNumber);
    this.address = UserInputValidator.normalizeNullableAddress(address);
    this.email = UserInputValidator.normalizeNullableEmail(email);
  }

  public static PatchUserRequest of(
      String sub, String name, String gender, String nickname,
      String phoneNumber, String address, String email) {
    return PatchUserRequest.builder()
        .sub(sub)
        .name(name)
        .gender(gender)
        .nickname(nickname)
        .phoneNumber(phoneNumber)
        .address(address)
        .email(email)
        .build();
  }
}
