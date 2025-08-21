package com.memecommerce.api.user.converter;

import com.memecommerce.api.user.dto.UserRequestDto;
import com.memecommerce.api.user.dto.UserResponseDto;
import com.memecommerce.domain.user.entity.User;
import java.util.UUID;

public class UserConverter {
  // #1 테스트
  public static UserResponseDto toResponseDto(User user){
    return UserResponseDto.builder()
        .userName(user.getName())
        .phoneNumber(user.getPhoneNumber())
        .build();
  }

  public static User toEntity(UserRequestDto requestDto){
    if (requestDto.getProviderUserId() == null || requestDto.getProviderUserId().isBlank()) {
      throw new IllegalArgumentException("providerUserId is required");
    }
    return User.builder()
        .userId(requestDto.getProviderUserId())
        .dataType("USER")
        .email(requestDto.getCustomEmail())
        .name(requestDto.getName())
        .provider(requestDto.getProvider())
        .age(requestDto.getCustomAge())
        .ageGroup(requestDto.getCustomAgeGroup())
        .phoneNumber(requestDto.getCustomContact())
        .build();
  }
}
