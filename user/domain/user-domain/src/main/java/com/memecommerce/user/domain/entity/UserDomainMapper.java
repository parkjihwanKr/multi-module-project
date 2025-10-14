package com.memecommerce.user.domain.entity;

public class UserDomainMapper {
  public static UserView toResponseDto(User user){
    return UserView.builder()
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
