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
  public static final String FIELD_REACTION_COUNT = "reactionCount";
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
  public static final String NAME_REACTION_COUNT = "#reactionCount";
  public static final String NAME_CREATED_AT = "#createdAt";
  public static final String NAME_UPDATED_AT = "#updatedAt";
  public static final String NAME_VER = "#ver";

  public static final String VALUE_POST_ID = ":postId";
  public static final String VALUE_PARENT_COMMENT_ID = ":parentCommentId";
  public static final String VALUE_CONTENT = ":content";
  public static final String VALUE_REPLY_COUNT_ZERO = ":replyCountZero";
  public static final String VALUE_REPLY_COUNT_INCREMENT = ":replyCountIncrement";
  public static final String VALUE_REPLY_COUNT_DECREMENT = ":replyCountDecrement";
  public static final String VALUE_REACTION_COUNT_ZERO = ":reactionCountZero";
  public static final String VALUE_REACTION_COUNT_INCREMENT = ":reactionCountIncrement";
  public static final String VALUE_REACTION_COUNT_DECREMENT = ":reactionCountDecrement";
  public static final String VALUE_UPDATED_AT = ":updatedAt";
  public static final String VALUE_VER_ZERO = ":verZero";
  public static final String VALUE_VER_INCREMENT = ":verIncrement";

  public static final String KEY_CONDITION_POST_ID =
      NAME_POST_ID + " = " + VALUE_POST_ID;

  public static final String KEY_CONDITION_PARENT_COMMENT_ID =
      NAME_PARENT_COMMENT_ID + " = " + VALUE_PARENT_COMMENT_ID;

  public static final String FILTER_TOP_LEVEL_COMMENT =
      "attribute_not_exists(" + NAME_PARENT_COMMENT_ID + ")";

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID =
      "attribute_not_exists(" + NAME_ID + ")";

  public static final String CONDITION_ATTRIBUTE_EXISTS_ID =
      "attribute_exists(" + NAME_ID + ")";

  public static final String SOFT_DELETE =
      "SET "
          + NAME_CONTENT + " = " + VALUE_CONTENT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_VER + " = if_not_exists("
          + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;

  public static final String PATCH =
      "SET "
          + NAME_CONTENT + " = " + VALUE_CONTENT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_VER + " = if_not_exists("
          + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;

  public static final String INCREASE_REPLY_COUNT =
      "SET "
          + NAME_REPLY_COUNT + " = if_not_exists("
          + NAME_REPLY_COUNT + ", " + VALUE_REPLY_COUNT_ZERO + ") + "
          + VALUE_REPLY_COUNT_INCREMENT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_VER + " = if_not_exists("
          + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;

  public static final String DECREASE_REPLY_COUNT =
      "SET "
          + NAME_REPLY_COUNT + " = "
          + NAME_REPLY_COUNT + " - " + VALUE_REPLY_COUNT_DECREMENT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_VER + " = if_not_exists("
          + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;

  public static final String INCREASE_REACTION_COUNT =
      "SET "
          + NAME_REACTION_COUNT + " = if_not_exists("
          + NAME_REACTION_COUNT + ", " + VALUE_REACTION_COUNT_ZERO + ") + "
          + VALUE_REACTION_COUNT_INCREMENT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_VER + " = if_not_exists("
          + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;

  public static final String DECREASE_REACTION_COUNT =
      "SET "
          + NAME_REACTION_COUNT + " = "
          + NAME_REACTION_COUNT + " - " + VALUE_REACTION_COUNT_DECREMENT + ", "
          + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
          + NAME_VER + " = if_not_exists("
          + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;

  public static final String CONDITION_CAN_DECREASE_REACTION_COUNT =
      CONDITION_ATTRIBUTE_EXISTS_ID
          + " AND "
          + NAME_REACTION_COUNT
          + " >= "
          + VALUE_REACTION_COUNT_DECREMENT;

  public static final String CONDITION_CAN_DECREASE_REPLY_COUNT =
      CONDITION_ATTRIBUTE_EXISTS_ID
          + " AND "
          + NAME_REPLY_COUNT
          + " >= "
          + VALUE_REPLY_COUNT_DECREMENT;
}
