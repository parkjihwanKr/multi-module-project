package com.memecommerce.user.infra.mapper;

import com.memecommerce.user.infra.constants.UserDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class UserNicknameQueryMapper {
  private UserNicknameQueryMapper() {}

  public static Map<String, String> expressionAttributeNames() {
    return UserDdbConstants.NICKNAME_QUERY_EXPRESSION_ATTRIBUTE_NAMES;
  }

  public static Map<String, AttributeValue> buildNicknameValues(String nickname) {
    return Map.of(
        UserDdbConstants.VALUE_NICKNAME,
        AttributeValue.fromS(nickname)
    );
  }
}
