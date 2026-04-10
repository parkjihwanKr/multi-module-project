package com.memecommerce.memeemoji.infra.constants;

import java.util.Map;

public final class MemeEmojiDdbConstants {
  private MemeEmojiDdbConstants() {}

  // 1) Attribute names
  public static final String FIELD_ID = "id";
  public static final String FIELD_MEME_ID = "memeId";
  public static final String FIELD_EMOJI_ID = "emojiId";
  public static final String FIELD_OWNER_SUB = "ownerSub";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_IS_DELETED = "isDeleted";
  public static final String FIELD_DELETED_AT = "deletedAt";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";

  // 2) Condition expressions
  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID =
      "attribute_not_exists(" + FIELD_ID + ")";

  public static final String NAME_STATUS = "#status";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";

  public static final String VALUE_APPROVED = ":approved";
  public static final String VALUE_REJECTED = ":rejected";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_VER_INC = ":verInc";

  public static final String STATUS_PENDING = "PENDING";
  public static final String STATUS_APPROVED = "APPROVED";
  public static final String STATUS_REJECTED = "REJECTED";

  public static final String APPROVE_MEME_EMOJI =
      "SET "
          + NAME_STATUS + " = " + VALUE_APPROVED + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String REJECT_MEME_EMOJI =
      "SET "
          + NAME_STATUS + " = " + VALUE_REJECTED + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String CONDITION_EXISTS_ID_AND_STATUS_PENDING =
      "attribute_exists(" + FIELD_ID + ") AND "
          + NAME_STATUS + " = :pending";

  public static final Map<String, String> APPROVE_EXPRESSION_ATTRIBUTE_NAMES = Map.of(
      NAME_STATUS, FIELD_STATUS,
      NAME_UPDATED_AT, FIELD_UPDATED_AT,
      NAME_VER, FIELD_VER
  );

  public static final Map<String, String> REJECT_EXPRESSION_ATTRIBUTE_NAMES = Map.of(
      NAME_STATUS, FIELD_STATUS,
      NAME_UPDATED_AT, FIELD_UPDATED_AT,
      NAME_VER, FIELD_VER
  );
}