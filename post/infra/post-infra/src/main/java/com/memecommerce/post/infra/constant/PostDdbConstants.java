package com.memecommerce.post.infra.constant;

public final class PostDdbConstants {
  private PostDdbConstants(){}

  public static final String FIELD_ID = "id";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_TITLE = "title";
  public static final String FIELD_CONTENT = "content";
  public static final String FIELD_TYPE = "type";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_IMAGE_KEY_LIST = "imageKeyList";
  public static final String FIELD_COMMENT_COUNT = "commentCount";
  public static final String FIELD_REACTION_COUNT = "reactionCount";
  public static final String FIELD_PINNED = "pinned";
  public static final String FIELD_DELETED = "deleted";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_DELETED_AT = "deletedAt";
  public static final String FIELD_VER = "ver";

  public static final String INDEX_USER_SUB_CREATED_AT = "UserSubCreatedAtIndex";
  public static final String INDEX_STATUS_CREATED_AT = "StatusCreatedAtIndex";
  public static final String INDEX_TYPE_CREATED_AT = "TypeCreatedAtIndex";

  public static final String NAME_ID = "#id";
  public static final String NAME_USER_SUB = "#userSub";
  public static final String NAME_TITLE = "#title";
  public static final String NAME_TYPE = "#type";
  public static final String NAME_STATUS = "#status";
  public static final String NAME_IMAGE_KEY_LIST = "#imageKeyList";
  public static final String NAME_COMMENT_COUNT = "#commentCount";
  public static final String NAME_REACTION_COUNT = "#reactionCount";
  public static final String NAME_PINNED = "#pinned";
  public static final String NAME_DELETED = "#deleted";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";

  public static final String VALUE_USER_SUB = ":userSub";
  public static final String VALUE_STATUS = ":status";
  public static final String VALUE_DELETED = ":deleted";

  public static final String KEY_CONDITION_USER_SUB =
      NAME_USER_SUB + " = " + VALUE_USER_SUB;

  public static final String KEY_CONDITION_STATUS =
      NAME_STATUS + " = " + VALUE_STATUS;

  public static final String FILTER_NOT_DELETED =
      "("
          + NAME_DELETED
          + " = "
          + VALUE_DELETED
          + " OR attribute_not_exists("
          + NAME_DELETED
          + "))";

  public static final String CONDITION_ID_NOT_EXISTS =
      "attribute_not_exists(" + NAME_ID + ")";
}
