package com.memecommerce.meme.infra.constants;

public final class MemeDdbConstants {

  private MemeDdbConstants() {}

  // 1) Attribute
  public static final String ATTR_ID = "id";
  public static final String ATTR_VER = "ver";
  public static final String ATTR_NAME = "name";
  public static final String ATTR_DESCRIPTION = "description";
  public static final String ATTR_HIGHLIGHT = "highlight";
  public static final String ATTR_STATUS = "status";
  public static final String ATTR_ALLOW_DERIVATIVE = "allowDerivative";
  public static final String ATTR_ALLOW_COMMERCIAL_USE = "allowCommercialUse";
  public static final String ATTR_CREATED_AT = "createdAt";
  public static final String ATTR_UPDATED_AT = "updatedAt";
  public static final String ATTR_IS_DELETED = "isDeleted";
  public static final String ATTR_DELETED_AT = "deletedAt";

  // 2) Expression name
  public static final String EXPR_NAME_PK = "#pk";
  public static final String EXPR_NAME_VER = "#ver";
  public static final String EXPR_NAME_NAME = "#name";
  public static final String EXPR_NAME_DESCRIPTION = "#description";
  public static final String EXPR_NAME_UPDATED_AT = "#updatedAt";
  public static final String EXPR_NAME_IS_DELETED = "#isDeleted";
  public static final String EXPR_NAME_DELETED_AT = "#deletedAt";
  public static final String EXPR_STATUS = "#status";
  public static final String EXPR_NAME_ALLOW_DERIVATIVE = "#allowDerivative";
  public static final String EXPR_NAME_ALLOW_COMMERCIAL_USE = "#allowCommercialUse";

  // 3) Expression value
  public static final String EXPR_VALUE_NAME = ":name";
  public static final String EXPR_VALUE_DESCRIPTION = ":description";
  public static final String EXPR_VALUE_UPDATED_AT = ":updatedAt";
  public static final String EXPR_VALUE_VER = ":ver";
  public static final String EXPR_VALUE_VER_INC = ":verInc";
  public static final String EXPR_VALUE_TRUE = ":true";
  public static final String EXPR_VALUE_FALSE = ":false";
  public static final String EXPR_VALUE_IS_DELETED = ":isDeleted";
  public static final String EXPR_VALUE_DELETED_AT = ":deletedAt";
  public static final String EXPR_VALUE_STATUS = ":status";
  public static final String EXPR_VALUE_ALLOW_DERIVATIVE = ":allowDerivative";
  public static final String EXPR_VALUE_ALLOW_COMMERCIAL_USE = ":allowCommercialUse";

  // 4) Condition expression
  public static final String EXPR_CONDITION_ATTRIBUTE_NOT_EXISTS_PK =
      "attribute_not_exists(" + EXPR_NAME_PK + ")";

  public static final String EXPR_CONDITION_EXISTS_ID_AND_VER =
      "attribute_exists(" + EXPR_NAME_PK + ") AND " + EXPR_NAME_VER + " = " + EXPR_VALUE_VER;

  public static final String EXPR_CONDITION_EXISTS_ID_AND_NOT_DELETED_AND_VER =
      "attribute_exists(" + EXPR_NAME_PK + ") "
          + "AND (attribute_not_exists(" + EXPR_NAME_IS_DELETED + ") "
          + "OR " + EXPR_NAME_IS_DELETED + " = " + EXPR_VALUE_FALSE + ") "
          + "AND " + EXPR_NAME_VER + " = " + EXPR_VALUE_VER;

  public static final String EXPR_CONDITION_EXISTS_ID_AND_DELETED_TRUE_AND_VER =
      "attribute_exists(" + EXPR_NAME_PK + ") "
          + "AND " + EXPR_NAME_IS_DELETED + " = " + EXPR_VALUE_TRUE + " "
          + "AND " + EXPR_NAME_VER + " = " + EXPR_VALUE_VER;

  // 5) Update expression
  public static final String EXPR_UPDATE_PATCH_MEME =
      "SET "
          + EXPR_NAME_NAME + " = " + EXPR_VALUE_NAME + ", "
          + EXPR_NAME_DESCRIPTION + " = " + EXPR_VALUE_DESCRIPTION + ", "
          + EXPR_NAME_UPDATED_AT + " = " + EXPR_VALUE_UPDATED_AT + " "
          + "ADD " + EXPR_NAME_VER + " " + EXPR_VALUE_VER_INC;

  public static final String EXPR_UPDATE_SOFT_DELETE_MEME =
      "SET "
          + EXPR_NAME_UPDATED_AT + " = " + EXPR_VALUE_UPDATED_AT + ", "
          + EXPR_NAME_IS_DELETED + " = " + EXPR_VALUE_IS_DELETED + ", "
          + EXPR_NAME_DELETED_AT + " = " + EXPR_VALUE_DELETED_AT + ", "
          + EXPR_STATUS + " = " + EXPR_VALUE_STATUS + " "
          + "ADD " + EXPR_NAME_VER + " " + EXPR_VALUE_VER_INC;

  public static final String EXPR_UPDATE_RESTORE_MEME =
      "SET "
          + EXPR_NAME_UPDATED_AT + " = " + EXPR_VALUE_UPDATED_AT + ", "
          + EXPR_NAME_IS_DELETED + " = " + EXPR_VALUE_IS_DELETED + " "
          + "REMOVE " + EXPR_NAME_DELETED_AT + " "
          + "ADD " + EXPR_NAME_VER + " " + EXPR_VALUE_VER_INC;

  public static final String EXPR_KEY_CONDITION_STATUS =
      EXPR_STATUS + " = " + EXPR_VALUE_STATUS;
}
