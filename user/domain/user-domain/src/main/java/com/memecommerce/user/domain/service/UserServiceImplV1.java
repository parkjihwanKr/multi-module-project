package com.memecommerce.user.domain.service;

import com.memecommerce.user.domain.dto.PatchRoleResult;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserDomainMapper;
import com.memecommerce.user.domain.entity.UserView;
import com.memecommerce.user.domain.repository.UserRepositoryV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.core.exception.SdkException;

@RequiredArgsConstructor
public class UserServiceImplV1 implements UserServiceV1{

  private final UserRepositoryV1 userRepository;
  private final Clock clock = Clock.systemUTC();

  @Override
  public UserView getUserInfo(String sub){
    User user = userRepository.findBySub(sub)
        .orElseThrow(()-> new RuntimeException("유저를 찾을 수 없습니다."));
    return UserDomainMapper.toResponseDto(user);
  }

  @Override
  public void touchLastLogin(String sub) {
    if (sub == null || sub.isBlank()) {
      throw new IllegalArgumentException("sub is required");
    }

    final int maxAttempts = 4;
    // 가벼운 지수 백오프 -> throttlingException
    long[] backoffMs = {60, 120, 240};

    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        userRepository.updateLastLoginAt(sub, Instant.now(clock));
        return;
      } catch (SdkException e) {
        if (attempt == maxAttempts) {
          throw new IllegalStateException(
              "Failed to touch lastLoginAt; check table name/PK('sub') and IAM permissions", e);
        }
        try {
          Thread.sleep(backoffMs[Math.min(attempt - 1, backoffMs.length - 1)]);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          throw new RuntimeException(ie);
        }
      }
    }
  }

  @Override
  public User patchMyInfo(String sub, UserView userView) {
    return userRepository.patchMyInfo(sub, userView);
  }

  @Override
  public String getNickname(String sub) {
    return userRepository.getNicknameBySubOrThrow(sub);
  }

  @Override
  public PatchRoleResult patchRoleAndReturn(String sub, String requestRole) {
    if(sub == null || sub.isEmpty())
      throw new IllegalArgumentException("sub is required");
    if(requestRole == null || requestRole.isEmpty())
      throw new IllegalArgumentException("requestRole is required");
    return userRepository.patchRoleAndReturn(sub, requestRole);
  }

  @Override
  public String isAllowedRoleAndGetNickname(String sub) {
    User allowedUser = userRepository.getUser(sub);
    if(allowedUser.getRole().getAuthority().equals("ROLE_USER"))
      throw new IllegalStateException("해당 유저는 권한이 없습니다.");
    return allowedUser.getNickname();
  }

  @Override
  public String getPubId(String sub) {
    return userRepository.getPubIdBySubOrThrow(sub);
  }
}
