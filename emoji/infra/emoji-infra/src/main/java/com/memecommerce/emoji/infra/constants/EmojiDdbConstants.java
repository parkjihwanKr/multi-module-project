package com.memecommerce.emoji.infra.constants;

public final class EmojiDdbConstants {
  private EmojiDdbConstants() {}
  public static final String ID = "id";
  public static final String OWNER_SUB = "ownerSub";
  public static final String NAME = "name";
  public static final String DESCRIPTION = "description";
  public static final String STATUS = "status";
  public static final String TAGS = "tags";
  public static final String PRICE = "price";
  public static final String CREATED_AT = "createdAt";
  public static final String UPDATED_AT = "updatedAt";
  public static final String SALE_START_AT = "saleStartAt";
  public static final String SALE_END_AT = "saleEndAt";
  public static final String IS_DELETED = "isDeleted";
  public static final String DELETED_AT = "deletedAt";
  public static final String VER = "ver";
  public static final String PRIMARY_IMAGE_KEY = "primaryImageKey";
  public static final String EMOJI_IMAGE_REFS = "emojiImageRefs";
  public static final String IS_DERIVATIVE = "isDerivative";
  public static final String SEARCHABLE = "searchable";
  public static final String SEARCH_BOOST_SCORE = "searchBoostScore";
  public static final String REJECT_REASON = "rejectReason";
  public static final String REFUND_REASON = "refundReason";

  public static final String FILE_ID = "fileId";
  public static final String FILE_KEY = "fileKey";
  public static final String ORIGINAL_FILENAME = "originalFilename";
  public static final String MIME_TYPE = "mimeType";
  public static final String SIZE = "size";
  public static final String PRIMARY = "primary";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID
      = "attribute_not_exists(id)";
  public static final String PK = "pk";
  public static final String SK = "sk";

  public static final String FIELD_ID = "id";
  public static final String INDEX_ALL_BY_CREATED_AT = "StatusCreatedAtIndex";
  public static final String INDEX_OWNER_BY_CREATED_AT = "OwnerSubCreatedAtIndex";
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
  public static final String VALUE_OWNER_SUB = ":ownerSub";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_IS_DELETED = ":isDeleted";
  public static final String VALUE_REJECTED = ":rejected";

  // 8) Expression value key - atomic update
  public static final String VALUE_PENDING = ":pending";
  public static final String VALUE_ACTIVE = ":active";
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

  public static final String REPLACE_PRIMARY_EMOJI_IMAGE =
      "SET "
          + NAME_PRIMARY_IMAGE_KEY + " = " + VALUE_PRIMARY_IMAGE_KEY + ", "
          + NAME_EMOJI_IMAGE_REFS + " = " + VALUE_EMOJI_IMAGE_REFS + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String SOFT_DELETE_EMOJI =
      "SET "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_IS_DELETED + " = " + VALUE_TRUE + ", "
          + NAME_DELETED_AT + " = " + VALUE_DELETE_AT + " "
          + "ADD " + NAME_VER + " " + VALUE_VER_INC;

  public static final String RESTORE_EMOJI =
      "SET "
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

  public static final String CONDITION_EXISTS_ID_AND_VER_AND_NOT_REJECTED =
      CONDITION_EXISTS_ID_AND_VER + " "
          + "AND " + NAME_STATUS + " <> " + VALUE_REJECTED;

  public static final String CONDITION_EXISTS_ID_AND_STATUS_PENDING =
      "attribute_exists(" + NAME_ID + ") "
          + "AND " + NAME_STATUS + " = " + VALUE_PENDING;

  public static final String CONDITION_EXISTS_ID_AND_STATUS_PENDING_AND_VER =
      CONDITION_EXISTS_ID_AND_STATUS_PENDING + " "
          + "AND " + NAME_VER + " = " + VALUE_VER;

  public static final String CONDITION_EXISTS_ID_AND_NOT_DELETED =
      "attribute_exists(" + NAME_ID + ") "
          + "AND " + NAME_IS_DELETED + " = " + VALUE_FALSE + " "
          + "AND attribute_not_exists(" + NAME_DELETED_AT + ")";

  public static final String CONDITION_EXISTS_ID_AND_DELETED_AND_NOT_REJECTED =
      "attribute_exists(" + NAME_ID + ") "
          + "AND (" + NAME_IS_DELETED + " = " + VALUE_TRUE
          + " OR attribute_exists(" + NAME_DELETED_AT + ")) "
          + "AND " + NAME_STATUS + " <> " + VALUE_REJECTED;

}
