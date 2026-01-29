package com.memecommerce.user.infra.factory;

import com.memecommerce.user.domain.converter.UserCreateSpec;
import com.memecommerce.user.domain.converter.UserPatchSpec;
import com.memecommerce.user.domain.entity.User;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/** Persistence와 Domain의 데이터 변환 */
public class UserFactory {
  private final Clock clock;
  public UserFactory(Clock clock){
    this.clock = Objects.requireNonNull(clock);
  }

  public User draft(String sub){
    Instant now = Instant.now(clock);
    return User.builder()
        .sub(sub)
        .lastLoginAt(now)
        .build();
  }
  public static User.UserBuilder merged(
      User current, UserCreateSpec userView){
    return current.toBuilder()
        .name(userView.getName() != null ? userView.getName() : current.getName())
        .nickname(userView.getNickname() != null ? userView.getNickname() : current.getId())
        .address(userView.getAddress() != null ? userView.getAddress() : current.getAddress())
        .phoneNumber(userView.getPhoneNumber() != null ? userView.getPhoneNumber() : current.getPhoneNumber())
        .updatedAt(Instant.now());
  }

  public static User.UserBuilder merged(
      User current, UserPatchSpec spec){
    return current.toBuilder()
        .nickname(spec.getNickname() != null ? spec.getNickname() : current.getId())
        .address(spec.getAddress() != null ? spec.getAddress() : current.getAddress())
        .phoneNumber(spec.getPhoneNumber() != null ? spec.getPhoneNumber() : current.getPhoneNumber())
        .updatedAt(Instant.now());
  }

  public static User merged(User current, String status){
    return current.toBuilder()
        .status(status)
        .updatedAt(Instant.now())
        .build();
  }
}
