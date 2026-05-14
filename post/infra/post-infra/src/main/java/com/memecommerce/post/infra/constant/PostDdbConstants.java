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

  public static final String NAME_ID = "#id";

  public static final String CONDITION_ID_NOT_EXISTS =
      "attribute_not_exists(" + NAME_ID + ")";
}
