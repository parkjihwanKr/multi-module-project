package com.memecommerce.user.export.usecase.command;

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
  private final String email;
  private final String phoneNumber;
  private final String nickname;
  private final String name;
  private final Gender gender;

  @Builder
  private PatchUserCommand(
      String sub, String address, String email,
      String phoneNumber, String nickname, String name, String gender){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.address = UserInputValidator.normalizeNullableAddress(address);
    this.email = UserInputValidator.normalizeNullableEmail(email);
    this.phoneNumber = UserInputValidator.normalizeNullablePhoneNumber(phoneNumber);
    this.nickname = UserInputValidator.normalizeNullableNickname(nickname);
    this.name = UserInputValidator.normalizeNullableName(name);
    String normalizedGender = UserInputValidator.normalizeNullableGender(gender);
    this.gender = normalizedGender == null ? null : Gender.fromCode(normalizedGender);
  }

  public static PatchUserCommand from(PatchUserRequest request){
    return PatchUserCommand.builder()
        .sub(request.getSub())
        .name(request.getName())
        .gender(request.getGender())
        .nickname(request.getNickname())
        .phoneNumber(request.getPhoneNumber())
        .email(request.getEmail())
        .address(request.getAddress())
        .build();
  }
}
