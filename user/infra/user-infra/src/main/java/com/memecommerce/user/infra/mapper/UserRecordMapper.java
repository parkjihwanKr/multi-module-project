package com.memecommerce.user.infra.mapper;

import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.constants.UserDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class UserRecordMapper extends UserItemMapper {
  private UserRecordMapper() {}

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
        .build();
  }
}
