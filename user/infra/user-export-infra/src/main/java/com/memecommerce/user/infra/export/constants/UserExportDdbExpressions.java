package com.memecommerce.user.infra.export.constants;

import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import java.util.Map;

public class UserExportDdbExpressions {
  private UserExportDdbExpressions() {}

  public static final String KEY_CONDITION_ROLE =
      UserExportDdbTokens.NAME_ROLE + " = " + UserExportDdbTokens.VALUE_ROLE;
  public static final Map<String, String> ROLE_QUERY_EXPRESSION_ATTRIBUTE_NAMES = Map.of(
      UserExportDdbTokens.NAME_ROLE, UserDdbSchema.FIELD_ROLE
  );
}
