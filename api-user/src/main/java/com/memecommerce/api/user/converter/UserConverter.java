package com.memecommerce.api.user.converter;

import com.memecommerce.api.user.dto.UserResponseDto;
import com.memecommerce.domain.user.entity.User;

public class UserConverter {
  // #1 테스트
  public static UserResponseDto toResponseDto(User user){
    return UserResponseDto.builder()
        .userName(user.getName())
        .phoneNumber(user.getContact())
        .build();
  }
}
