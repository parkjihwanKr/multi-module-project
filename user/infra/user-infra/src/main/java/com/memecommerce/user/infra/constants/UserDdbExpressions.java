package com.memecommerce.user.infra.constants;

import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import java.util.Map;

public final class UserDdbExpressions {

  private UserDdbExpressions() {}

  public static final String KEY_CONDITION_ROLE =
      UserDdbTokens.NAME_ROLE + " = " + UserDdbTokens.VALUE_ROLE;

  public static final String KEY_CONDITION_NICKNAME =
      UserDdbTokens.NAME_NICKNAME + " = " + UserDdbTokens.VALUE_NICKNAME;

  public static final String CONDITION_ATTRIBUTE_EXISTS_SUB =
      "attribute_exists(" + UserDdbTokens.NAME_SUB + ")";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_SUB =
      "attribute_not_exists(" + UserDdbTokens.NAME_SUB + ")";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_OUTBOX_ID =
      "attribute_not_exists(" + UserDdbTokens.NAME_OUTBOX_ID + ")";

  public static final String CONDITION_EXISTS_SUB_AND_NOT_DELETED =
      CONDITION_ATTRIBUTE_EXISTS_SUB
          + " AND (attribute_not_exists(" + UserDdbTokens.NAME_DELETED + ") OR "
          + UserDdbTokens.NAME_DELETED + " = " + UserDdbTokens.VALUE_FALSE + ")";

  public static final String CONDITION_EXISTS_SUB_AND_DELETED =
      CONDITION_ATTRIBUTE_EXISTS_SUB
          + " AND "
          + UserDdbTokens.NAME_DELETED
          + " = "
          + UserDdbTokens.VALUE_TRUE;

  public static final String CONDITION_RESTORE_WITHIN_WITHDRAWAL_PERIOD =
      CONDITION_EXISTS_SUB_AND_DELETED
          + " AND " + UserDdbTokens.NAME_UPDATED_AT + " > " + UserDdbTokens.VALUE_RESTORE_CUTOFF
          + " AND (attribute_not_exists(" + UserDdbTokens.NAME_WITHDRAWAL_STATE + ") OR "
          + UserDdbTokens.NAME_WITHDRAWAL_STATE + " = " + UserDdbTokens.VALUE_WITHDRAWAL_PENDING + ")";

  public static final String UPDATE_SET_UPDATED_AT =
      "SET "
          + UserDdbTokens.NAME_UPDATED_AT
          + " = "
          + UserDdbTokens.VALUE_UPDATED_AT;

  public static final String UPDATE_SET_ROLE =
      "SET "
          + UserDdbTokens.NAME_ROLE
          + " = "
          + UserDdbTokens.VALUE_ROLE
          + ", "
          + UserDdbTokens.NAME_UPDATED_AT
          + " = "
          + UserDdbTokens.VALUE_UPDATED_AT;

  public static final String UPDATE_SOFT_DELETE =
      "SET "
          + UserDdbTokens.NAME_DELETED
          + " = "
          + UserDdbTokens.VALUE_TRUE
          + ", "
          + UserDdbTokens.NAME_WITHDRAWAL_STATE + " = " + UserDdbTokens.VALUE_WITHDRAWAL_PENDING
          + ", "
          + UserDdbTokens.NAME_UPDATED_AT
          + " = "
          + UserDdbTokens.VALUE_UPDATED_AT;

  public static final String UPDATE_RESTORE =
      "SET "
          + UserDdbTokens.NAME_DELETED
          + " = "
          + UserDdbTokens.VALUE_FALSE
          + ", "
          + UserDdbTokens.NAME_UPDATED_AT
          + " = "
          + UserDdbTokens.VALUE_UPDATED_AT
          + " REMOVE " + UserDdbTokens.NAME_WITHDRAWAL_STATE;

  public static final String UPDATE_ASSIGN_NICKNAME =
      UserDdbTokens.NAME_NICKNAME + " = " + UserDdbTokens.VALUE_NICKNAME;

  public static final String UPDATE_ASSIGN_NAME =
      UserDdbTokens.NAME_NAME + " = " + UserDdbTokens.VALUE_NAME;

  public static final String UPDATE_ASSIGN_GENDER =
      UserDdbTokens.NAME_GENDER + " = " + UserDdbTokens.VALUE_GENDER;

  public static final String UPDATE_ASSIGN_PHONE_NUMBER =
      UserDdbTokens.NAME_PHONE_NUMBER + " = " + UserDdbTokens.VALUE_PHONE_NUMBER;

  public static final String UPDATE_ASSIGN_ADDRESS =
      UserDdbTokens.NAME_ADDRESS + " = " + UserDdbTokens.VALUE_ADDRESS;

  public static final String UPDATE_ASSIGN_EMAIL =
      UserDdbTokens.NAME_EMAIL + " = " + UserDdbTokens.VALUE_EMAIL;

  public static final String UPDATE_LAST_LOGIN_AT =
      "SET "
          + UserDdbTokens.NAME_LAST_LOGIN_AT
          + " = "
          + UserDdbTokens.VALUE_LAST_LOGIN_AT
          + ", "
          + UserDdbTokens.NAME_UPDATED_AT
          + " = "
          + UserDdbTokens.VALUE_UPDATED_AT;

  public static final Map<String, String> ROLE_QUERY_EXPRESSION_ATTRIBUTE_NAMES = Map.of(
      UserDdbTokens.NAME_ROLE, UserDdbSchema.FIELD_ROLE
  );

  public static final Map<String, String> NICKNAME_QUERY_EXPRESSION_ATTRIBUTE_NAMES = Map.of(
      UserDdbTokens.NAME_NICKNAME, UserDdbSchema.FIELD_NICKNAME
  );

  public static Map<String, String> existsSubExpressionAttributeNames() {
    return Map.of(
        UserDdbTokens.NAME_SUB, UserDdbSchema.FIELD_SUB
    );
  }

  public static Map<String, String> notDeletedExpressionAttributeNames() {
    return Map.of(
        UserDdbTokens.NAME_SUB, UserDdbSchema.FIELD_SUB,
        UserDdbTokens.NAME_DELETED, UserDdbSchema.FIELD_DELETED
    );
  }

  public static Map<String, String> updateRoleExpressionAttributeNames() {
    return Map.of(
        UserDdbTokens.NAME_SUB, UserDdbSchema.FIELD_SUB,
        UserDdbTokens.NAME_ROLE, UserDdbSchema.FIELD_ROLE,
        UserDdbTokens.NAME_UPDATED_AT, UserDdbSchema.FIELD_UPDATED_AT
    );
  }

  public static Map<String, String> updateLastLoginAtExpressionAttributeNames() {
    return Map.of(
        UserDdbTokens.NAME_LAST_LOGIN_AT, UserDdbSchema.FIELD_LAST_LOGIN_AT,
        UserDdbTokens.NAME_UPDATED_AT, UserDdbSchema.FIELD_UPDATED_AT
    );
  }

  public static Map<String, String> softDeleteExpressionAttributeNames() {
    return Map.of(
        UserDdbTokens.NAME_SUB, UserDdbSchema.FIELD_SUB,
        UserDdbTokens.NAME_DELETED, UserDdbSchema.FIELD_DELETED,
        UserDdbTokens.NAME_UPDATED_AT, UserDdbSchema.FIELD_UPDATED_AT,
        UserDdbTokens.NAME_WITHDRAWAL_STATE, UserDdbSchema.FIELD_WITHDRAWAL_STATE
    );
  }

  public static Map<String, String> restoreExpressionAttributeNames() {
    return softDeleteExpressionAttributeNames();
  }

  public static Map<String, String> patchMyInfoExpressionAttributeNames(
      boolean patchNickname,
      boolean patchName,
      boolean patchGender,
      boolean patchPhoneNumber,
      boolean patchAddress,
      boolean patchEmail
  ) {
    MapBuilder builder = new MapBuilder()
        .put(UserDdbTokens.NAME_UPDATED_AT, UserDdbSchema.FIELD_UPDATED_AT);

    if (patchNickname) {
      builder.put(UserDdbTokens.NAME_NICKNAME, UserDdbSchema.FIELD_NICKNAME);
    }

    if (patchName) {
      builder.put(UserDdbTokens.NAME_NAME, UserDdbSchema.FIELD_NAME);
    }

    if (patchGender) {
      builder.put(UserDdbTokens.NAME_GENDER, UserDdbSchema.FIELD_GENDER);
    }

    if (patchPhoneNumber) {
      builder.put(UserDdbTokens.NAME_PHONE_NUMBER, UserDdbSchema.FIELD_PHONE_NUMBER);
    }

    if (patchAddress) {
      builder.put(UserDdbTokens.NAME_ADDRESS, UserDdbSchema.FIELD_ADDRESS);
    }

    if (patchEmail) {
      builder.put(UserDdbTokens.NAME_EMAIL, UserDdbSchema.FIELD_EMAIL);
    }

    return builder.build();
  }

  public static String buildPatchMyInfoUpdateExpression(
      boolean patchNickname,
      boolean patchName,
      boolean patchGender,
      boolean patchPhoneNumber,
      boolean patchAddress,
      boolean patchEmail
  ) {
    StringBuilder builder = new StringBuilder("SET ");
    builder.append(UserDdbTokens.NAME_UPDATED_AT)
        .append(" = ")
        .append(UserDdbTokens.VALUE_UPDATED_AT);

    if (patchNickname) {
      appendSet(builder, UPDATE_ASSIGN_NICKNAME);
    }

    if (patchName) {
      appendSet(builder, UPDATE_ASSIGN_NAME);
    }

    if (patchGender) {
      appendSet(builder, UPDATE_ASSIGN_GENDER);
    }

    if (patchPhoneNumber) {
      appendSet(builder, UPDATE_ASSIGN_PHONE_NUMBER);
    }

    if (patchAddress) {
      appendSet(builder, UPDATE_ASSIGN_ADDRESS);
    }

    if (patchEmail) {
      appendSet(builder, UPDATE_ASSIGN_EMAIL);
    }

    return builder.toString();
  }

  private static void appendSet(StringBuilder builder, String assignment) {
    builder.append(", ").append(assignment);
  }

  private static final class MapBuilder {

    private final java.util.LinkedHashMap<String, String> values = new java.util.LinkedHashMap<>();

    private MapBuilder put(String name, String field) {
      values.put(name, field);
      return this;
    }

    private Map<String, String> build() {
      return Map.copyOf(values);
    }
  }
}
