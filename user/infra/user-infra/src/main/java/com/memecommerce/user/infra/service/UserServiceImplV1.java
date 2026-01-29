package com.memecommerce.user.infra.service;

import com.memecommerce.user.domain.converter.UserPatchSpec;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.port.repository.UserRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.core.exception.SdkException;

@RequiredArgsConstructor
public class UserServiceImplV1 implements UserServiceV1 {

  private final UserFactory userFactory;
  private final UserRepositoryV1 userRepository;

  @Override
  public User getUserInfo(String sub){
    return userRepository.findBySub(sub)
        .orElseThrow(()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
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
        // draft : user의 최소 정보 : sub, lastLoginAt만 가지는 정보
        User user = userFactory.draft(sub);
        userRepository.updateLastLoginAt(user);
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
  public User patchMyInfo(String sub, UserPatchSpec spec) {
    return userRepository.patchMyInfo(sub, spec);
  }

  @Override
  public String getNickname(String sub) {
    return userRepository.getNicknameBySubOrThrow(sub);
  }

  @Override
  public User patchRoleAndReturn(String sub, String requestRole) {
    if(sub == null || sub.isEmpty())
      throw new IllegalArgumentException("sub is required");
    if(requestRole == null || requestRole.isEmpty())
      throw new IllegalArgumentException("requestRole is required");
    return userRepository.patchRoleAndReturn(sub, requestRole);
  }

  @Override
  public void validateUserOrThrow(String sub) {
    userRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }
}
