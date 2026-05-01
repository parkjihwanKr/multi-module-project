package com.memecommerce.user.port.usecase.general.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.port.usecase.general.request.PatchUserRequest;
import com.memecommerce.user.port.validator.UserInputValidator;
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

  @Builder
  private PatchUserCommand(
      String sub, String address, String email,
      String phoneNumber, String nickname, String name){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.address = UserInputValidator.normalizeNullableAddress(address);
    this.email = UserInputValidator.normalizeNullableEmail(email);
    this.phoneNumber = UserInputValidator.normalizeNullablePhoneNumber(phoneNumber);
    this.nickname = UserInputValidator.normalizeNullableNickname(nickname);
    this.name = UserInputValidator.normalizeNullableName(name);
  }

  public static PatchUserCommand from(PatchUserRequest request){
    return PatchUserCommand.builder()
        .sub(request.getSub())
        .name(request.getName())
        .nickname(request.getNickname())
        .phoneNumber(request.getPhoneNumber())
        .email(request.getEmail())
        .address(request.getAddress())
        .build();
  }
}
