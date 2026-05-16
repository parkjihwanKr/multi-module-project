package com.memecommerce.comment.infra.constant;

public final class CommentDdbConstants {
  private CommentDdbConstants(){}

  public static final String FIELD_ID = "id";
  public static final String FIELD_POST_ID = "postId";
  public static final String FIELD_PARENT_COMMENT_ID = "parentCommentId";
  public static final String FIELD_ROOT_COMMENT_ID = "rootCommentId";
  public static final String FIELD_USER_SUB = "userSub";
  public static final String FIELD_CONTENT = "content";
  public static final String FIELD_REPLY_COUNT = "replyCount";
  public static final String FIELD_CREATED_AT = "createdAt";
  public static final String FIELD_UPDATED_AT = "updatedAt";
  public static final String FIELD_VER = "ver";

  public static final String INDEX_POST_ID_CREATED_AT = "PostIdCreatedAtIndex";
  public static final String INDEX_PARENT_COMMENT_ID_CREATED_AT =
      "ParentCommentIdCreatedAtIndex";

  public static final String NAME_ID = "#id";
  public static final String NAME_POST_ID = "#postId";
  public static final String NAME_PARENT_COMMENT_ID = "#parentCommentId";
  public static final String NAME_ROOT_COMMENT_ID = "#rootCommentId";
  public static final String NAME_USER_SUB = "#userSub";
  public static final String NAME_CONTENT = "#content";
  public static final String NAME_REPLY_COUNT = "#replyCount";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";

  public static final String VALUE_POST_ID = ":postId";

  public static final String KEY_CONDITION_POST_ID =
      NAME_POST_ID + " = " + VALUE_POST_ID;

  public static final String FILTER_TOP_LEVEL_COMMENT =
      "attribute_not_exists(" + NAME_PARENT_COMMENT_ID + ")";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID =
      "attribute_not_exists(" + NAME_ID + ")";
}
