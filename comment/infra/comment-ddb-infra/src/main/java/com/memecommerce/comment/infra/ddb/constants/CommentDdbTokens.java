package com.memecommerce.comment.infra.ddb.constants;

public final class CommentDdbTokens {
  private CommentDdbTokens() {}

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
}
