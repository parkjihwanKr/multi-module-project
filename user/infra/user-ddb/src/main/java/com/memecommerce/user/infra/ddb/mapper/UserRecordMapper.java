package com.memecommerce.user.infra.ddb.mapper;

import com.memecommerce.user.domain.entity.Gender;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class UserRecordMapper extends UserItemMapper {
  private UserRecordMapper() {}

  public static Map<String, AttributeValue> toCreateItem(User user, Instant now) {
    if (user == null) {
      return Map.of();
    }

    // 1) 생성/수정 시간 보정
    Instant createdAt = firstNonNull(user.getCreatedAt(), now);
    Instant updatedAt = firstNonNull(user.getUpdatedAt(), createdAt);

    // 2) DDB 저장 Item 조립
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(UserDdbSchema.FIELD_SUB, UserDdbAttributeValues.s(user.getSub()));
    putIfHasText(item, UserDdbSchema.FIELD_ID, user.getId());
    putIfHasText(item, UserDdbSchema.FIELD_EMAIL, user.getEmail());
    putIfHasText(item, UserDdbSchema.FIELD_PROVIDER_NAME, user.getProvider());
    putIfHasText(item, UserDdbSchema.FIELD_NICKNAME, user.getNickname());
    putIfHasText(item, UserDdbSchema.FIELD_NAME, user.getName());
    putIfHasText(item, UserDdbSchema.FIELD_GENDER,
        user.getGender() == null ? null : user.getGender().getCode());
    putIfHasText(item, UserDdbSchema.FIELD_PHONE_NUMBER, user.getPhoneNumber());
    putIfHasText(item, UserDdbSchema.FIELD_ADDRESS, user.getAddress());

    if (user.getRole() != null) {
      putIfHasText(item, UserDdbSchema.FIELD_ROLE, user.getRole().getAuthority());
    }

    putIfHasText(item, UserDdbSchema.FIELD_PUB_ID, user.getPubId());

    if (user.getLastLoginAt() != null) {
      item.put(UserDdbSchema.FIELD_LAST_LOGIN_AT, UserDdbAttributeValues.n(user.getLastLoginAt().toEpochMilli()));
    }

    item.put(UserDdbSchema.FIELD_CREATED_AT, UserDdbAttributeValues.n(createdAt.toEpochMilli()));
    item.put(UserDdbSchema.FIELD_UPDATED_AT, UserDdbAttributeValues.n(updatedAt.toEpochMilli()));
    item.put(UserDdbSchema.FIELD_DELETED, UserDdbAttributeValues.bool(user.isDeleted()));

    return item;
  }

  public static User toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;

    String roleAuthority = UserItemMapper.stringValue(item, UserDdbSchema.FIELD_ROLE);

    return User.builder()
        .sub(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_SUB))
        .id(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_ID))
        .email(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_EMAIL))
        .provider(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_PROVIDER_NAME))
        .nickname(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_NICKNAME))
        .phoneNumber(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_PHONE_NUMBER))
        .address(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_ADDRESS))
        .gender(Gender.fromCode(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_GENDER)))
        .role(roleAuthority == null ? null : Role.fromAuthority(roleAuthority))
        .pubId(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_PUB_ID))
        .lastLoginAt(UserItemMapper.instantValue(item, UserDdbSchema.FIELD_LAST_LOGIN_AT))
        .createdAt(UserItemMapper.instantValue(item, UserDdbSchema.FIELD_CREATED_AT))
        .updatedAt(UserItemMapper.instantValue(item, UserDdbSchema.FIELD_UPDATED_AT))
        .name(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_NAME))
        .birthDate(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_BIRTH_DATE))
        .age(UserItemMapper.integerValue(item, UserDdbSchema.FIELD_AGE))
        .status(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_STATUS))
        .ageGroup(UserItemMapper.stringValue(item, UserDdbSchema.FIELD_AGE_GROUP))
        .ver(UserItemMapper.longValue(item, UserDdbSchema.FIELD_VER))
        .deleted(UserItemMapper.booleanValue(item, UserDdbSchema.FIELD_DELETED))
        .build();
  }

  private static void putIfHasText(Map<String, AttributeValue> item, String key, String value) {
    if (hasText(value)) {
      item.put(key, UserDdbAttributeValues.s(value));
    }
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }

  @SafeVarargs
  protected static <T> T firstNonNull(T... values) {
    for (T value : values) {
      if (value != null) {
        return value;
      }
    }

    return null;
  }
}
