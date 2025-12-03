package com.memecommerce.user.api.converter;

import com.memecommerce.user.domain.converter.UserCreateSpec;
import com.memecommerce.user.domain.converter.UserPatchSpec;

public class UserApiConverter {
  private UserApiConverter(){}
  public static UserCreateSpec toCreateSpec(
      String sub, String email, String name, String phoneNumber, String nickname, String address){
    return UserCreateSpec.builder()
        .sub(sub)
        .email(email)
        .name(name)
        .phoneNumber(phoneNumber)
        .nickname(nickname)
        .address(address)
        .build();
  }

  public static UserPatchSpec toPatchSpec(
      String name, String phoneNumber, String nickname, String address){
    return UserPatchSpec.builder()
        .name(name)
        .phoneNumber(phoneNumber)
        .nickname(nickname)
        .address(address)
        .build();
  }
}
