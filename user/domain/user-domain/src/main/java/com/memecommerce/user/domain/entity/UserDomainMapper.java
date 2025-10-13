package com.memecommerce.user.domain.entity;

public class UserDomainMapper {
  public static UserView toResponseDto(User user){
    return UserView.builder()
        .id(user.getId())
        .name(user.getName())
        .email(user.getEmail())
        .sub(user.getSub())
        .phoneNumber(user.getPhoneNumber())
        .ver(user.getVer())
        .build();
  }
}
