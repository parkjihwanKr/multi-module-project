package com.memecommerce.api.user.service;

import com.memecommerce.api.user.dto.UserRequestDto;
import com.memecommerce.api.user.dto.UserResponseDto;
import com.memecommerce.domain.user.entity.User;
import java.util.UUID;

public interface UserServiceV1 {
  void saveOne(UserRequestDto requestDto);
  UserResponseDto getUserInfo(UUID userId, String dataType);
}
