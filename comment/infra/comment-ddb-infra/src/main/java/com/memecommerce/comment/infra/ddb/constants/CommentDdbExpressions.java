package com.memecommerce.comment.infra.ddb.constants;

import com.memecommerce.comment.infra.ddb.schema.CommentDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CommentDdbExpressions {
  private CommentDdbExpressions() {}

  public static final String NAME_ID = CommentDdbTokens.NAME_ID;
  public static final String NAME_POST_ID = CommentDdbTokens.NAME_POST_ID;
  public static final String NAME_PARENT_COMMENT_ID = CommentDdbTokens.NAME_PARENT_COMMENT_ID;
  public static final String NAME_ROOT_COMMENT_ID = CommentDdbTokens.NAME_ROOT_COMMENT_ID;
  public static final String NAME_USER_SUB = CommentDdbTokens.NAME_USER_SUB;
  public static final String NAME_CONTENT = CommentDdbTokens.NAME_CONTENT;
  public static final String NAME_REPLY_COUNT = CommentDdbTokens.NAME_REPLY_COUNT;
  public static final String NAME_REACTION_COUNT = CommentDdbTokens.NAME_REACTION_COUNT;
  public static final String NAME_CREATED_AT = CommentDdbTokens.NAME_CREATED_AT;
  public static final String NAME_UPDATED_AT = CommentDdbTokens.NAME_UPDATED_AT;
  public static final String NAME_VER = CommentDdbTokens.NAME_VER;

  public static final String VALUE_POST_ID = CommentDdbTokens.VALUE_POST_ID;
  public static final String VALUE_PARENT_COMMENT_ID = CommentDdbTokens.VALUE_PARENT_COMMENT_ID;
  public static final String VALUE_CONTENT = CommentDdbTokens.VALUE_CONTENT;
  public static final String VALUE_REPLY_COUNT_ZERO = CommentDdbTokens.VALUE_REPLY_COUNT_ZERO;
  public static final String VALUE_REPLY_COUNT_INCREMENT =
      CommentDdbTokens.VALUE_REPLY_COUNT_INCREMENT;
  public static final String VALUE_REPLY_COUNT_DECREMENT =
      CommentDdbTokens.VALUE_REPLY_COUNT_DECREMENT;
  public static final String VALUE_REACTION_COUNT_ZERO =
      CommentDdbTokens.VALUE_REACTION_COUNT_ZERO;
  public static final String VALUE_REACTION_COUNT_INCREMENT =
      CommentDdbTokens.VALUE_REACTION_COUNT_INCREMENT;
  public static final String VALUE_REACTION_COUNT_DECREMENT =
      CommentDdbTokens.VALUE_REACTION_COUNT_DECREMENT;
  public static final String VALUE_UPDATED_AT = CommentDdbTokens.VALUE_UPDATED_AT;
  public static final String VALUE_VER_ZERO = CommentDdbTokens.VALUE_VER_ZERO;
  public static final String VALUE_VER_INCREMENT = CommentDdbTokens.VALUE_VER_INCREMENT;

  public static String keyConditionPostId() {
    return NAME_POST_ID + " = " + VALUE_POST_ID;
  }

  public static String keyConditionParentCommentId() {
    return NAME_PARENT_COMMENT_ID + " = " + VALUE_PARENT_COMMENT_ID;
  }

  public static String filterTopLevelComment() {
    return "attribute_not_exists(" + NAME_PARENT_COMMENT_ID + ")";
  }

  public static String conditionAttributeNotExistsId() {
    return "attribute_not_exists(" + NAME_ID + ")";
  }

  public static String conditionAttributeExistsId() {
    return "attribute_exists(" + NAME_ID + ")";
  }

  public static String conditionCanDecreaseReactionCount() {
    return conditionAttributeExistsId()
        + " AND "
        + NAME_REACTION_COUNT
        + " >= "
        + VALUE_REACTION_COUNT_DECREMENT;
  }

  public static String conditionCanDecreaseReplyCount() {
    return conditionAttributeExistsId()
        + " AND "
        + NAME_REPLY_COUNT
        + " >= "
        + VALUE_REPLY_COUNT_DECREMENT;
  }

  public static String updateSoftDelete() {
    return "SET "
        + NAME_CONTENT + " = " + VALUE_CONTENT + ", "
        + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
        + NAME_VER + " = if_not_exists("
        + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;
  }

  public static String updatePatch() {
    return "SET "
        + NAME_CONTENT + " = " + VALUE_CONTENT + ", "
        + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
        + NAME_VER + " = if_not_exists("
        + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;
  }

  public static String updateIncreaseReplyCount() {
    return "SET "
        + NAME_REPLY_COUNT + " = if_not_exists("
        + NAME_REPLY_COUNT + ", " + VALUE_REPLY_COUNT_ZERO + ") + "
        + VALUE_REPLY_COUNT_INCREMENT + ", "
        + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
        + NAME_VER + " = if_not_exists("
        + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;
  }

  public static String updateDecreaseReplyCount() {
    return "SET "
        + NAME_REPLY_COUNT + " = "
        + NAME_REPLY_COUNT + " - " + VALUE_REPLY_COUNT_DECREMENT + ", "
        + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
        + NAME_VER + " = if_not_exists("
        + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;
  }

  public static String updateIncreaseReactionCount() {
    return "SET "
        + NAME_REACTION_COUNT + " = if_not_exists("
        + NAME_REACTION_COUNT + ", " + VALUE_REACTION_COUNT_ZERO + ") + "
        + VALUE_REACTION_COUNT_INCREMENT + ", "
        + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
        + NAME_VER + " = if_not_exists("
        + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;
  }

  public static String updateDecreaseReactionCount() {
    return "SET "
        + NAME_REACTION_COUNT + " = "
        + NAME_REACTION_COUNT + " - " + VALUE_REACTION_COUNT_DECREMENT + ", "
        + NAME_UPDATED_AT + " = " + VALUE_UPDATED_AT + ", "
        + NAME_VER + " = if_not_exists("
        + NAME_VER + ", " + VALUE_VER_ZERO + ") + " + VALUE_VER_INCREMENT;
  }

  public static Map<String, String> namesForFields() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(NAME_ID, CommentDdbSchema.FIELD_ID);
    names.put(NAME_POST_ID, CommentDdbSchema.FIELD_POST_ID);
    names.put(NAME_PARENT_COMMENT_ID, CommentDdbSchema.FIELD_PARENT_COMMENT_ID);
    names.put(NAME_ROOT_COMMENT_ID, CommentDdbSchema.FIELD_ROOT_COMMENT_ID);
    names.put(NAME_USER_SUB, CommentDdbSchema.FIELD_USER_SUB);
    names.put(NAME_CONTENT, CommentDdbSchema.FIELD_CONTENT);
    names.put(NAME_REPLY_COUNT, CommentDdbSchema.FIELD_REPLY_COUNT);
    names.put(NAME_REACTION_COUNT, CommentDdbSchema.FIELD_REACTION_COUNT);
    names.put(NAME_CREATED_AT, CommentDdbSchema.FIELD_CREATED_AT);
    names.put(NAME_UPDATED_AT, CommentDdbSchema.FIELD_UPDATED_AT);
    names.put(NAME_VER, CommentDdbSchema.FIELD_VER);
    return names;
  }
}