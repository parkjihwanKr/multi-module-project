package com.memecommerce.domain.user.converter;

import com.memecommerce.domain.user.dto.UserResponseDto;
import com.memecommerce.domain.user.entity.User;

public class UserConverter {
  public static UserResponseDto toResponseDto(User user){
    return UserResponseDto.builder()
        .userName(user.getName())
        .phoneNumber(user.getContact())
        .build();
  }
}
