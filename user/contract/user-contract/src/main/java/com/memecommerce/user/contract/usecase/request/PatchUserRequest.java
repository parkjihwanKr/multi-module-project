package com.memecommerce.user.contract.usecase.request;

import com.memecommerce.user.contract.validator.UserInputValidator;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchUserRequest {

  private final String sub;
  private final String gender;
  private final String nickname;
  private final String phoneNumber;
  private final String address;

  @Builder
  private PatchUserRequest(
      String sub, String gender, String nickname,
      String phoneNumber, String address) {
    this.sub = UserInputValidator.normalizeRequiredSub(sub);
    this.gender = UserInputValidator.normalizeNullableGender(gender);
    this.nickname = UserInputValidator.normalizeNullableNickname(nickname);
    this.phoneNumber = UserInputValidator.normalizeNullablePhoneNumber(phoneNumber);
    this.address = UserInputValidator.normalizeNullableAddress(address);
  }

  public static PatchUserRequest of(
      String sub, String gender, String nickname,
      String phoneNumber, String address) {
    return PatchUserRequest.builder()
        .sub(sub)
        .gender(gender)
        .nickname(nickname)
        .phoneNumber(phoneNumber)
        .address(address)
        .build();
  }
}
