package com.memecommerce.user.infra.mapper;


import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.item.UserItem;

public final class UserDynamoMapper {
  private UserDynamoMapper() {}

  public static User toDomain(UserItem item) {
    if (item == null) return null;
    return User.builder()
        .userId(item.getUserId())
        .dataType(item.getDataType())
        .email(item.getEmail())
        .phoneNumber(item.getPhone())
        .sub(item.getSub())
        .build();
  }

  public static UserItem toItem(User user, long nowMillis) {
    if (user == null) return null;

    return UserItem.builder()
        .userId(user.getUserId())
        .phone(user.getPhoneNumber())
        .email(user.getEmail())
        .dataType(user.getDataType())
        .build();
  }
}
