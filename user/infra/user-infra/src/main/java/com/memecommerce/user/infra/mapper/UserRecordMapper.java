package com.memecommerce.user.infra.mapper;

import static com.memecommerce.user.infra.mapper.UserDdbAttributeValues.n;
import static com.memecommerce.user.infra.mapper.UserDdbAttributeValues.s;

import com.memecommerce.user.domain.entity.Gender;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.constants.UserDdbConstants;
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
    item.put(UserDdbConstants.FIELD_SUB, s(user.getSub()));
    putIfHasText(item, UserDdbConstants.FIELD_EMAIL, user.getEmail());
    putIfHasText(item, UserDdbConstants.FIELD_PROVIDER_NAME, user.getProvider());
    putIfHasText(item, UserDdbConstants.FIELD_NICKNAME, user.getNickname());
    putIfHasText(item, UserDdbConstants.FIELD_NAME, user.getName());
    putIfHasText(item, UserDdbConstants.FIELD_GENDER,
        user.getGender() == null ? null : user.getGender().getCode());
    putIfHasText(item, UserDdbConstants.FIELD_PHONE_NUMBER, user.getPhoneNumber());
    putIfHasText(item, UserDdbConstants.FIELD_ADDRESS, user.getAddress());

    if (user.getRole() != null) {
      putIfHasText(item, UserDdbConstants.FIELD_ROLE, user.getRole().getAuthority());
    }

    putIfHasText(item, UserDdbConstants.FIELD_PUB_ID, user.getPubId());

    if (user.getLastLoginAt() != null) {
      item.put(UserDdbConstants.FIELD_LAST_LOGIN_AT, n(user.getLastLoginAt().toEpochMilli()));
    }

    item.put(UserDdbConstants.FIELD_CREATED_AT, n(createdAt.toEpochMilli()));
    item.put(UserDdbConstants.FIELD_UPDATED_AT, n(updatedAt.toEpochMilli()));
    item.put(UserDdbConstants.FIELD_DELETED, UserDdbAttributeValues.bool(user.isDeleted()));

    return item;
  }

  public static User toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;

    String roleAuthority = stringValue(item, UserDdbConstants.FIELD_ROLE);

    return User.builder()
        .sub(stringValue(item, UserDdbConstants.FIELD_SUB))
        .id(stringValue(item, UserDdbConstants.FIELD_ID))
        .email(stringValue(item, UserDdbConstants.FIELD_EMAIL))
        .provider(stringValue(item, UserDdbConstants.FIELD_PROVIDER_NAME))
        .nickname(stringValue(item, UserDdbConstants.FIELD_NICKNAME))
        .phoneNumber(stringValue(item, UserDdbConstants.FIELD_PHONE_NUMBER))
        .address(stringValue(item, UserDdbConstants.FIELD_ADDRESS))
        .gender(Gender.fromCode(stringValue(item, UserDdbConstants.FIELD_GENDER)))
        .role(roleAuthority == null ? null : Role.fromAuthority(roleAuthority))
        .pubId(stringValue(item, UserDdbConstants.FIELD_PUB_ID))
        .lastLoginAt(instantValue(item, UserDdbConstants.FIELD_LAST_LOGIN_AT))
        .createdAt(instantValue(item, UserDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantValue(item, UserDdbConstants.FIELD_UPDATED_AT))
        .name(stringValue(item, UserDdbConstants.FIELD_NAME))
        .birthDate(stringValue(item, UserDdbConstants.FIELD_BIRTH_DATE))
        .age(integerValue(item, UserDdbConstants.FIELD_AGE))
        .status(stringValue(item, UserDdbConstants.FIELD_STATUS))
        .ageGroup(stringValue(item, UserDdbConstants.FIELD_AGE_GROUP))
        .ver(longValue(item, UserDdbConstants.FIELD_VER))
        .deleted(booleanValue(item, UserDdbConstants.FIELD_DELETED))
        .build();
  }

  private static void putIfHasText(Map<String, AttributeValue> item, String key, String value) {
    if (hasText(value)) {
      item.put(key, s(value));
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
