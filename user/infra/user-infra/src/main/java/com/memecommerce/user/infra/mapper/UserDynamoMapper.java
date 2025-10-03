package com.memecommerce.user.infra.mapper;

import com.memecommerce.user.domain.entity.User;

public final class UserDynamoMapper {
  private UserDynamoMapper() {}

  public static User toDomain(User user, long nowMillis){
    if (user == null) return null;

    return User.builder()
        .sub(user.getSub())
        .role(user.getRole())
        .phoneNumber(user.getPhoneNumber())
        .email(user.getEmail())
        .build();
  }
}
