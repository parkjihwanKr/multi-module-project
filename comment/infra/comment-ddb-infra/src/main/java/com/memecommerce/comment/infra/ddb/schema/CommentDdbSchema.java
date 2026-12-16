package com.memecommerce.comment.infra.ddb.schema;

public final class CommentDdbSchema {
  private CommentDdbSchema() {}

  public static final String FIELD_ID = "id";
  public static final String FIELD_POST_ID = "postId";
  public static final String FIELD_COMMERCE_CATALOG_ID = "commerceCatalogId";
  public static final String FIELD_RATING = "rating";
  public static final String FIELD_MODERATION_STATUS = "moderationStatus";
  public static final String FIELD_MODERATION_REASON = "moderationReason";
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
  public static final String INDEX_COMMERCE_CATALOG_ID_CREATED_AT =
      "CommerceCatalogIdCreatedAtIndex";
  public static final String INDEX_PARENT_COMMENT_ID_CREATED_AT =
      "ParentCommentIdCreatedAtIndex";
}
