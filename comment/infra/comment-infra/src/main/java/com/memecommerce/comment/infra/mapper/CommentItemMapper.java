package com.memecommerce.comment.infra.mapper;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.constant.CommentDdbConstants;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CommentItemMapper {
  private CommentItemMapper(){}

  public static Map<String, AttributeValue> toItem(Comment comment) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, CommentDdbConstants.FIELD_ID, comment.getId());
    putString(item, CommentDdbConstants.FIELD_POST_ID, comment.getPostId());
    putString(item, CommentDdbConstants.FIELD_PARENT_COMMENT_ID, comment.getParentCommentId());
    putString(item, CommentDdbConstants.FIELD_ROOT_COMMENT_ID, comment.getRootCommentId());
    putString(item, CommentDdbConstants.FIELD_USER_SUB, comment.getUserSub());
    putString(item, CommentDdbConstants.FIELD_CONTENT, comment.getContent());
    putLong(item, CommentDdbConstants.FIELD_REPLY_COUNT, (long) comment.getReplyCount());
    putLong(item, CommentDdbConstants.FIELD_REACTION_COUNT, (long) comment.getReactionCount());
    putInstant(item, CommentDdbConstants.FIELD_CREATED_AT, comment.getCreatedAt());
    putInstant(item, CommentDdbConstants.FIELD_UPDATED_AT, comment.getUpdatedAt());
    putLong(item, CommentDdbConstants.FIELD_VER, comment.getVer());
    return item;
  }

  public static Comment toDomain(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    }

    String id = stringValue(attrs, CommentDdbConstants.FIELD_ID);
    if (id == null || id.isBlank()) {
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    }

    return Comment.Builder.builder()
        .id(id)
        .postId(stringValue(attrs, CommentDdbConstants.FIELD_POST_ID))
        .parentCommentId(stringValue(attrs, CommentDdbConstants.FIELD_PARENT_COMMENT_ID))
        .rootCommentId(stringValue(attrs, CommentDdbConstants.FIELD_ROOT_COMMENT_ID))
        .userSub(stringValue(attrs, CommentDdbConstants.FIELD_USER_SUB))
        .content(stringValue(attrs, CommentDdbConstants.FIELD_CONTENT))
        .replyCount(intValue(attrs, CommentDdbConstants.FIELD_REPLY_COUNT, 0))
        .reactionCount(intValue(attrs, CommentDdbConstants.FIELD_REACTION_COUNT, 0))
        .createdAt(instantEpochMillisValue(attrs, CommentDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(attrs, CommentDdbConstants.FIELD_UPDATED_AT))
        .ver(longValue(attrs, CommentDdbConstants.FIELD_VER))
        .build();
  }

  public static AttributeValue stringAttr(String value) {
    return value == null ? null : AttributeValue.fromS(value);
  }

  public static AttributeValue longAttr(Long value) {
    return value == null ? null : AttributeValue.fromN(Long.toString(value));
  }

  public static AttributeValue instantEpochMillisAttr(Instant value) {
    return value == null ? null : AttributeValue.fromN(Long.toString(value.toEpochMilli()));
  }

  private static void putString(Map<String, AttributeValue> item, String fieldName, String value) {
    AttributeValue attr = stringAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putLong(Map<String, AttributeValue> item, String fieldName, Long value) {
    AttributeValue attr = longAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putInstant(Map<String, AttributeValue> item, String fieldName, Instant value) {
    AttributeValue attr = instantEpochMillisAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attr = item.get(fieldName);
    if (attr == null || Boolean.TRUE.equals(attr.nul())) return null;
    String value = attr.s();
    return value == null || value.isBlank() ? null : value;
  }

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attr = item.get(fieldName);
    if (attr == null || attr.n() == null || attr.n().isBlank()) return null;
    return Long.parseLong(attr.n());
  }

  private static int intValue(Map<String, AttributeValue> item, String fieldName, int defaultValue) {
    Long value = longValue(item, fieldName);
    return value == null ? defaultValue : Math.toIntExact(value);
  }

  private static Instant instantEpochMillisValue(Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }
}
