package com.memecommerce.domain.user.service;

import com.memecommerce.domain.user.converter.UserConverter;
import com.memecommerce.domain.user.dto.UserResponseDto;
import com.memecommerce.domain.user.entity.User;
import com.memecommerce.domain.user.repository.UserRepositoryV1;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceV1 {

  private final UserRepositoryV1 userRepositoryV1;

  @Transactional(readOnly = true)
  public UserResponseDto getUserInfo(UUID userId){
    User user = userRepositoryV1.findById(userId).orElseThrow(
        () -> new RuntimeException("해당 유저를 찾을 수 없습니다.")
    );
    return UserConverter.toResponseDto(user);
  }
}
