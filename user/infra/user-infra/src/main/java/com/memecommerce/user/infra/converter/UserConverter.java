package com.memecommerce.user.infra.converter;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserView;
import java.time.Instant;

/** Persistence와 Domain의 데이터 변환 */
public class UserConverter {
  public static User touchLoginBuilder(String sub, Instant at){
    return User.builder()
        .sub(sub)
        .lastLoginAt(at)
        .build();
  }
  public static User.UserBuilder merged(
      User current, UserView userView){
    return current.toBuilder()
        .name(userView.getName() != null ? userView.getName() : current.getName())
        .nickname(userView.getNickname() != null ? userView.getNickname() : current.getId())
        .address(userView.getAddress() != null ? userView.getAddress() : current.getAddress())
        .phoneNumber(userView.getPhoneNumber() != null ? userView.getPhoneNumber() : current.getPhoneNumber())
        .updatedAt(Instant.now());
  }

  public static User merged(User current, String status, Long nextVer){
    return current.toBuilder()
        .status(status)
        .updatedAt(Instant.now())
        .ver(nextVer)
        .build();
  }
}
