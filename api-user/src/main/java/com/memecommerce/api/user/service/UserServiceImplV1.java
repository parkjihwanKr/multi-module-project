package com.memecommerce.api.user.service;

import com.memecommerce.api.user.converter.UserConverter;
import com.memecommerce.api.user.dto.UserRequestDto;
import com.memecommerce.api.user.dto.UserResponseDto;
import com.memecommerce.domain.user.entity.User;
import com.memecommerce.domain.user.repository.UserRepositoryV1;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserServiceImplV1 implements UserServiceV1{

  private final UserRepositoryV1 userRepositoryV1;

  @Override
  @Transactional(readOnly = true)
  public UserResponseDto getUserInfo(UUID userId, String dataType){
    User user = userRepositoryV1.findById(userId.toString(), dataType)
        .orElseThrow(()-> new RuntimeException("유저를 찾을 수 없습니다."));
    return UserConverter.toResponseDto(user);
  }

  // #1 테스트
  @Override
  @Transactional
  public void saveOne(UserRequestDto requestDto){
    log.info("requestDto : {}", requestDto);
    User user = UserConverter.toEntity(requestDto);
    log.info("user : {}", user);
    userRepositoryV1.saveOne(user);
  }
}
