package com.memecommerce.user.domain.entity;

public class UserDomainMapper {
  public static UserView toResponseDto(User user){
    return UserView.builder()
        .name(user.getName())
        .email(user.getEmail())
        .id(user.getUserId())
        .phone(user.getPhoneNumber())
        .build();
  }
}
