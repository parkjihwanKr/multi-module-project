package com.memecommerce.user.infra.export.mapper;

import com.memecommerce.user.infra.export.constants.UserExportDdbExpressions;
import com.memecommerce.user.infra.export.constants.UserExportDdbTokens;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class UserRoleQueryMapper {
  private UserRoleQueryMapper() {}

  public static Map<String, String> expressionAttributeNames() {
    return UserExportDdbExpressions.ROLE_QUERY_EXPRESSION_ATTRIBUTE_NAMES;
  }

  public static Map<String, AttributeValue> buildRoleValues(String role) {
    return Map.of(
        UserExportDdbTokens.VALUE_ROLE,
        AttributeValue.builder().s(role).build()
    );
  }
}
