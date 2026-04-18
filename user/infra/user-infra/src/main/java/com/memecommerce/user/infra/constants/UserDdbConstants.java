package com.memecommerce.user.infra.constants;

import java.util.Map;

public final class UserDdbConstants {
  private UserDdbConstants() {}

  public static final String ROLE_INDEX = "RoleIndex";

  public static final String FIELD_SUB = "sub";
  public static final String FIELD_ID = "id";
  public static final String FIELD_EMAIL = "email";
  public static final String FIELD_PROVIDER_NAME = "providerName";
  public static final String FIELD_NICKNAME = "nickname";
  public static final String FIELD_PHONE_NUMBER = "phoneNumber";
  public static final String FIELD_ADDRESS = "address";
  public static final String FIELD_ROLE = "role";
  public static final String FIELD_PUB_ID = "pubId";
  public static final String FIELD_LAST_LOGIN_AT = "lastLoginAt";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_NAME = "name";
  public static final String FIELD_BIRTH_DATE = "birthDate";
  public static final String FIELD_AGE = "age";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_AGE_GROUP = "ageGroup";
  public static final String FIELD_VER = "ver";

  public static final String NAME_SUB = "#sub";
  public static final String NAME_ROLE = "#role";
  public static final String NAME_LAST_LOGIN_AT = "#lastLoginAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_NICKNAME = "#nickname";
  public static final String NAME_PHONE_NUMBER = "#phoneNumber";
  public static final String NAME_ADDRESS = "#address";
  public static final String NAME_EMAIL = "#email";

  public static final String VALUE_ROLE = ":role";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_LAST_LOGIN_AT = ":lastLoginAt";
  public static final String VALUE_NICKNAME = ":nickname";
  public static final String VALUE_PHONE_NUMBER = ":phoneNumber";
  public static final String VALUE_ADDRESS = ":address";
  public static final String VALUE_EMAIL = ":email";

  public static final String KEY_CONDITION_ROLE =
      NAME_ROLE + " = " + VALUE_ROLE;

  public static final String CONDITION_ATTRIBUTE_EXISTS_SUB =
      "attribute_exists(" + NAME_SUB + ")";

  public static final String UPDATE_LAST_LOGIN_AT =
      "SET " + NAME_LAST_LOGIN_AT + " = " + VALUE_LAST_LOGIN_AT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT;

  public static final Map<String, String> ROLE_QUERY_EXPRESSION_ATTRIBUTE_NAMES = Map.of(
      NAME_ROLE, FIELD_ROLE
  );
}
