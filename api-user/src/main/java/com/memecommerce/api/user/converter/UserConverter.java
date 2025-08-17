package com.memecommerce.api.user.converter;

import com.memecommerce.api.user.dto.UserRequestDto;
import com.memecommerce.api.user.dto.UserResponseDto;
import com.memecommerce.domain.user.entity.User;

public class UserConverter {
  // #1 테스트
  public static UserResponseDto toResponseDto(User user){
    return UserResponseDto.builder()
        .userName(user.getName())
        .phoneNumber(user.getPhoneNumber())
        .build();
  }

  public static User toEntity(UserRequestDto requestDto){
        return User.builder()
            .providerUserId(requestDto.getProviderUserId())
            .email(requestDto.getCustomEmail())
            .name(requestDto.getName())
            .provider(requestDto.getProvider())
            .age(requestDto.getCustomAge())
            .ageGroup(requestDto.getCustomAgeGroup())
            .phoneNumber(requestDto.getCustomAgeGroup())
            .build();
  }
}
