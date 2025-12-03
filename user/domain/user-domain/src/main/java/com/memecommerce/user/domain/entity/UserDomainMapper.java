package com.memecommerce.user.domain.entity;

import com.memecommerce.user.domain.converter.UserCreateSpec;

public class UserDomainMapper {
  public static UserCreateSpec toResponseDto(User user){
    return UserCreateSpec.builder()
        .id(user.getId())
        .nickname(user.getNickname())
        .name(user.getName())
        .email(user.getEmail())
        .role(user.getRole())
        .sub(user.getSub())
        .phoneNumber(user.getPhoneNumber())
        .address(user.getAddress())
        .ver(user.getVer())
        .build();
  }
}
