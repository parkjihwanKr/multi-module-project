package com.memecommerce.user.infra.mapper;

import com.memecommerce.user.infra.constants.UserDdbExpressions;
import com.memecommerce.user.infra.constants.UserDdbTokens;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class UserRoleQueryMapper {
  private UserRoleQueryMapper() {}

  public static Map<String, String> expressionAttributeNames() {
    return UserDdbExpressions.ROLE_QUERY_EXPRESSION_ATTRIBUTE_NAMES;
  }

  public static Map<String, AttributeValue> buildRoleValues(String role) {
    return Map.of(
        UserDdbTokens.VALUE_ROLE,
        AttributeValue.builder().s(role).build()
    );
  }
}
