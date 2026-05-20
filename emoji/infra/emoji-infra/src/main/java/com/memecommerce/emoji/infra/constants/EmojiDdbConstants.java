package com.memecommerce.emoji.infra.constants;

public final class EmojiDdbConstants {
  private EmojiDdbConstants() {}
  // 1) ?뚯씠釉????띿꽦
  public static final String PK = "pk";
  public static final String SK = "sk";

  public static final String FIELD_ID = "id";
  public static final String INDEX_ALL_BY_CREATED_AT = "gsi1";
  public static final String GSI1_PK = "gsi1Pk";
  public static final String GSI1_SK = "gsi1Sk";
  public static final String INDEX_OWNER_BY_CREATED_AT = "gsi2";
  public static final String GSI2_PK = "gsi2Pk";
  public static final String GSI2_SK = "gsi2Sk";

  public static final String KEY_ALL = "EMOJI";
  public static final String KEY_OWNER_PREFIX = "OWNER#";

  public static final String NAME_GSI1_PK = "#gsi1Pk";
  public static final String NAME_GSI2_PK = "#gsi2Pk";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_ID = "#id";
  public static final String NAME_NAME = "#name";
  public static final String NAME_DESCRIPTION = "#description";
  public static final String NAME_OWNER_SUB = "#ownerSub";
  public static final String NAME_PRIMARY_IMAGE_KEY = "#primaryImageKey";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_IS_DELETED = "#isDeleted";
  public static final String NAME_DELETED_AT = "#deletedAt";

  // 6) Expression alias - atomic update
  public static final String NAME_EMOJI_IMAGE_REFS = "#emojiImageRefs";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";

  // 7) Expression value key - query
  public static final String VALUE_GSI1_PK = ":gsi1Pk";
  public static final String VALUE_GSI2_PK = ":gsi2Pk";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_IS_DELETED = ":isDeleted";

  // 8) Expression value key - atomic update
  public static final String VALUE_PENDING = ":pending";
  public static final String VALUE_ACTIVE = ":active";
  public static final String VALUE_DELETE = ":delete";
  public static final String VALUE_NAME = ":name";
  public static final String VALUE_DESCRIPTION = ":description";
  public static final String VALUE_PRIMARY_IMAGE_KEY = ":primaryImageKey";
  public static final String VALUE_EMOJI_IMAGE_REFS = ":emojiImageRefs";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_VER = ":ver";
  public static final String VALUE_VER_INC = ":verInc";
  public static final String VALUE_FALSE = ":false";
  public static final String VALUE_TRUE = ":true";
  public static final String VALUE_DELETE_AT = ":deleteAt";
  // public static final String VALUE_NULL = ":null";

  // 9) Projection expression
  public static final String PROJECTION_SUMMARY =
      NAME_ID + ", "
          + NAME_NAME + ", "
          + NAME_DESCRIPTION + ", "
          + NAME_OWNER_SUB + ", "
          + NAME_STATUS + ", "
          + NAME_PRIMARY_IMAGE_KEY + ", "
          + NAME_CREATED_AT;

  // 10) Atomic update expression
  public static final String UPDATE_PATCH_EMOJI =
      "SET "
          + NAME_STATUS + " = " + VALUE_PENDING + ", "
          + NAME_NAME + " = " + VALUE_NAME + ", "
          + NAME_DESCRIPTION + " = " + VALUE_DESCRIPTION + ", "
          + NAME_PRIMARY_IMAGE_KEY + " = " + VALUE_PRIMARY_IMAGE_KEY + ", "
          + NAME_EMOJI_IMAGE_REFS + " = " + VALUE_EMOJI_IMAGE_REFS + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String APPROVE_EMOJI =
      "SET "
          + NAME_STATUS + " = " + VALUE_STATUS + ", "
          + NAME_EMOJI_IMAGE_REFS + " = " + VALUE_EMOJI_IMAGE_REFS + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String SOFT_DELETE_EMOJI =
      "SET "
          + NAME_STATUS + " = " + VALUE_DELETE + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_IS_DELETED + " = " + VALUE_TRUE + ", "
          + NAME_DELETED_AT + " = " + VALUE_DELETE_AT + ", "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String RESTORE_EMOJI =
      "SET "
          + NAME_STATUS + " = " + VALUE_PENDING + ", "
          + NAME_IS_DELETED + " = " + VALUE_FALSE + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "REMOVE " + NAME_DELETED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  // 11) Condition expression
  public static final String CONDITION_EXISTS_ID =
      "attribute_exists(" + NAME_ID + ")";

  public static final String CONDITION_EXISTS_ID_AND_VER =
      CONDITION_EXISTS_ID + " "
          + "AND " + NAME_VER + " = " + VALUE_VER;

  public static final String CONDITION_NOT_STATUS_DELETE =
      NAME_STATUS + " <> " + VALUE_DELETE;

  public static final String CONDITION_EXISTS_ID_AND_STATUS_PENDING =
      "attribute_exists(" + NAME_ID + ") "
          + "AND " + NAME_STATUS + " = " + VALUE_PENDING;

  public static final String CONDITION_EXISTS_ID_AND_STATUS_PENDING_AND_VER =
      CONDITION_EXISTS_ID_AND_STATUS_PENDING + " "
          + "AND " + NAME_VER + " = " + VALUE_VER;

  public static final String CONDITION_EXISTS_ID_AND_IS_DELETED_FALSE_AND_NOT_STATUS_DELETE =
      "attribute_exists(" + NAME_ID + ") "
          + "AND " + NAME_IS_DELETED + " = " + VALUE_FALSE + " "
          + "AND " + CONDITION_NOT_STATUS_DELETE;

  public static final String CONDITION_EXISTS_ID_AND_IS_DELETED_TRUE_AND_STATUS_DELETE =
      "attribute_exists(" + NAME_ID + ") "
          + "AND " + NAME_IS_DELETED + " = " + VALUE_TRUE + " "
          + "AND " + NAME_STATUS + " = " + VALUE_DELETE;

}
