package com.memecommerce.user.domain.service;

import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserDomainMapper;
import com.memecommerce.user.domain.entity.UserView;
import com.memecommerce.user.domain.repository.UserRepositoryV1;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.core.exception.SdkException;

@RequiredArgsConstructor
public class UserServiceImplV1 implements UserServiceV1{

  private final UserRepositoryV1 userRepository;
  private final Clock clock = Clock.systemUTC();

  @Override
  public UserView getUserInfo(String sub, Role role){
    // 해당 정렬 키는 아직 미구현 상태라 상수로 저장
    User user = userRepository.findBySubAndRole(sub, role)
        .orElseThrow(()-> new RuntimeException("유저를 찾을 수 없습니다."));
    return UserDomainMapper.toResponseDto(user);
  }

  @Override
  public void saveOne(User user){
    userRepository.saveOne(user);
  }

  @Override
  public void touchLastLogin(String sub, Role role) {
    if (sub == null || sub.isBlank()) {
      throw new IllegalArgumentException("sub is required");
    }

    final int maxAttempts = 4;
    // 가벼운 지수 백오프 -> throttlingException
    long[] backoffMs = {60, 120, 240};

    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        var userOpt = userRepository.findBySubAndRole(sub, role);            // GSI "sub" 조회
        if (userOpt.isPresent()) {
          var u = userOpt.get();
          userRepository.updateLastLoginAt(u.getSub(), u.getRole(), Instant.now(clock));
          return;
        }

        // 전파 지연 가능성 → 재시도
        if (attempt < maxAttempts) {
          Thread.sleep(backoffMs[Math.min(attempt - 1, backoffMs.length - 1)]);
          continue;
        }
        throw new IllegalStateException("User not found by sub (after retries): " + sub);
      } catch (SdkException e) {
        // GSI 미정의/메타 누락 등 인프라/스키마 오류 힌트 로깅
        // (예: "requires a secondary index without defining the index attributes..." 등)
        if (attempt == maxAttempts) {
          throw new IllegalStateException(
              "Failed to touch lastLoginAt; check GSI 'sub' mapping on UserItem", e);
        }
        try {
          Thread.sleep(backoffMs[Math.min(attempt - 1, backoffMs.length - 1)]);
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          throw new RuntimeException(ie);
        }
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        throw new RuntimeException(ie);
      }
    }
  }
}
