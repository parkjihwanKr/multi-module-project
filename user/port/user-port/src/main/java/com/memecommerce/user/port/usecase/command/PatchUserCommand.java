package com.memecommerce.user.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.contract.usecase.request.PatchUserRequest;
import com.memecommerce.user.contract.validator.UserInputValidator;
import com.memecommerce.user.domain.entity.Gender;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchUserCommand {
  private final String sub;
  private final String address;
  private final String phoneNumber;
  private final String nickname;
  private final Gender gender;

  @Builder
  private PatchUserCommand(
      String sub, String address,
      String phoneNumber, String nickname, String gender){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.address = UserInputValidator.normalizeNullableAddress(address);
    this.phoneNumber = UserInputValidator.normalizeNullablePhoneNumber(phoneNumber);
    this.nickname = UserInputValidator.normalizeNullableNickname(nickname);
    String normalizedGender = UserInputValidator.normalizeNullableGender(gender);
    this.gender = normalizedGender == null ? null : Gender.fromCode(normalizedGender);
  }

  public static PatchUserCommand from(PatchUserRequest request){
    return PatchUserCommand.builder()
        .sub(request.getSub())
        .gender(request.getGender())
        .nickname(request.getNickname())
        .phoneNumber(request.getPhoneNumber())
        .address(request.getAddress())
        .build();
  }
}
