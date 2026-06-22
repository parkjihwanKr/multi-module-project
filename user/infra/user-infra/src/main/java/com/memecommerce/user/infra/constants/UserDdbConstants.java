package com.memecommerce.user.infra.constants;

import java.util.Map;

public final class UserDdbConstants {
  private UserDdbConstants() {}

  public static final String ROLE_INDEX = "RoleIndex";
  public static final String NICKNAME_INDEX = "NicknameIndex";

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
  public static final String FIELD_GENDER = "gender";
  public static final String FIELD_BIRTH_DATE = "birthDate";
  public static final String FIELD_AGE = "age";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_AGE_GROUP = "ageGroup";
  public static final String FIELD_VER = "ver";
  public static final String FIELD_DELETED = "deleted";

  public static final String NAME_SUB = "#sub";
  public static final String NAME_ROLE = "#role";
  public static final String NAME_LAST_LOGIN_AT = "#lastLoginAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_NICKNAME = "#nickname";
  public static final String NAME_PHONE_NUMBER = "#phoneNumber";
  public static final String NAME_ADDRESS = "#address";
  public static final String NAME_EMAIL = "#email";
  public static final String NAME_NAME = "#name";
  public static final String NAME_GENDER = "#gender";
  public static final String NAME_DELETED = "#deleted";

  public static final String VALUE_ROLE = ":role";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_LAST_LOGIN_AT = ":lastLoginAt";
  public static final String VALUE_NICKNAME = ":nickname";
  public static final String VALUE_PHONE_NUMBER = ":phoneNumber";
  public static final String VALUE_ADDRESS = ":address";
  public static final String VALUE_EMAIL = ":email";
  public static final String VALUE_NAME = ":name";
  public static final String VALUE_GENDER = ":gender";
  public static final String VALUE_TRUE = ":true";
  public static final String VALUE_FALSE = ":false";

  public static final String KEY_CONDITION_ROLE =
      NAME_ROLE + " = " + VALUE_ROLE;
  public static final String KEY_CONDITION_NICKNAME =
      NAME_NICKNAME + " = " + VALUE_NICKNAME;

  public static final String CONDITION_ATTRIBUTE_EXISTS_SUB =
      "attribute_exists(" + NAME_SUB + ")";
  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_SUB =
      "attribute_not_exists(" + NAME_SUB + ")";
  public static final String CONDITION_EXISTS_SUB_AND_NOT_DELETED =
      CONDITION_ATTRIBUTE_EXISTS_SUB + " AND (attribute_not_exists(" + NAME_DELETED + ") OR "
          + NAME_DELETED + " = " + VALUE_FALSE + ")";
  public static final String CONDITION_EXISTS_SUB_AND_DELETED =
      CONDITION_ATTRIBUTE_EXISTS_SUB + " AND " + NAME_DELETED + " = " + VALUE_TRUE;

  public static final String UPDATE_SET_UPDATED_AT =
      "SET " + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT;
  public static final String UPDATE_SET_ROLE =
      "SET " + NAME_ROLE + " = " + VALUE_ROLE + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT;
  public static final String UPDATE_SOFT_DELETE =
      "SET " + NAME_DELETED + " = " + VALUE_TRUE + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT;
  public static final String UPDATE_RESTORE =
      "SET " + NAME_DELETED + " = " + VALUE_FALSE + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT;
  public static final String UPDATE_ASSIGN_NICKNAME =
      NAME_NICKNAME + " = " + VALUE_NICKNAME;
  public static final String UPDATE_ASSIGN_NAME =
      NAME_NAME + " = " + VALUE_NAME;
  public static final String UPDATE_ASSIGN_GENDER =
      NAME_GENDER + " = " + VALUE_GENDER;
  public static final String UPDATE_ASSIGN_PHONE_NUMBER =
      NAME_PHONE_NUMBER + " = " + VALUE_PHONE_NUMBER;
  public static final String UPDATE_ASSIGN_ADDRESS =
      NAME_ADDRESS + " = " + VALUE_ADDRESS;
  public static final String UPDATE_ASSIGN_EMAIL =
      NAME_EMAIL + " = " + VALUE_EMAIL;

  public static final String UPDATE_LAST_LOGIN_AT =
      "SET " + NAME_LAST_LOGIN_AT + " = " + VALUE_LAST_LOGIN_AT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT;

  public static final Map<String, String> ROLE_QUERY_EXPRESSION_ATTRIBUTE_NAMES = Map.of(
      NAME_ROLE, FIELD_ROLE
  );

  public static final Map<String, String> NICKNAME_QUERY_EXPRESSION_ATTRIBUTE_NAMES = Map.of(
      NAME_NICKNAME, FIELD_NICKNAME
  );
}
