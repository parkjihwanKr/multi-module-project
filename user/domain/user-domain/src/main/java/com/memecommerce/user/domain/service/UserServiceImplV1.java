package com.memecommerce.user.domain.service;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserDomainMapper;
import com.memecommerce.user.domain.entity.UserView;
import com.memecommerce.user.domain.repository.UserRepositoryV1;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserServiceImplV1 implements UserServiceV1{

  private final UserRepositoryV1 userRepositoryV1;

  @Override
  public UserView getUserInfo(UUID userId, String dataType){
    User user = userRepositoryV1.findById(userId.toString(), dataType)
        .orElseThrow(()-> new RuntimeException("유저를 찾을 수 없습니다."));
    return UserDomainMapper.toResponseDto(user);
  }

  @Override
  public void saveOne(User user){
    userRepositoryV1.saveOne(user);
  }

  @Override
  public void touchLastLogin(String email) {
    User user = userRepositoryV1.findByEmail(email).orElseThrow(
        ()-> new RuntimeException("이메일이 일치하는 유저가 없습니다."));
    userRepositoryV1.updateLastLoginAt(
        user.getUserId(), user.getDataType(), Instant.now());
  }
}
