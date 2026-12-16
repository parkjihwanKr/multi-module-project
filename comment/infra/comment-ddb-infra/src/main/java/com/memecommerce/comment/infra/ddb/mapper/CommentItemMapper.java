package com.memecommerce.comment.infra.ddb.mapper;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.ddb.schema.CommentDdbSchema;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CommentItemMapper {
  private CommentItemMapper(){}

  public static Map<String, AttributeValue> toItem(Comment comment) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, CommentDdbSchema.FIELD_ID, comment.getId());
    putString(item, CommentDdbSchema.FIELD_POST_ID, comment.getPostId());
    putString(item, CommentDdbSchema.FIELD_COMMERCE_CATALOG_ID, comment.getCommerceCatalogId());
    if (comment.getRating() != null)
      putLong(item, CommentDdbSchema.FIELD_RATING, comment.getRating().longValue());
    putString(item, CommentDdbSchema.FIELD_MODERATION_STATUS, comment.getModerationStatus());
    putString(item, CommentDdbSchema.FIELD_MODERATION_REASON, comment.getModerationReason());
    putString(item, CommentDdbSchema.FIELD_PARENT_COMMENT_ID, comment.getParentCommentId());
    putString(item, CommentDdbSchema.FIELD_ROOT_COMMENT_ID, comment.getRootCommentId());
    putString(item, CommentDdbSchema.FIELD_USER_SUB, comment.getUserSub());
    putString(item, CommentDdbSchema.FIELD_CONTENT, comment.getContent());
    putLong(item, CommentDdbSchema.FIELD_REPLY_COUNT, (long) comment.getReplyCount());
    putLong(item, CommentDdbSchema.FIELD_REACTION_COUNT, (long) comment.getReactionCount());
    putInstant(item, CommentDdbSchema.FIELD_CREATED_AT, comment.getCreatedAt());
    putInstant(item, CommentDdbSchema.FIELD_UPDATED_AT, comment.getUpdatedAt());
    putLong(item, CommentDdbSchema.FIELD_VER, comment.getVer());
    return item;
  }

  public static Comment toDomain(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    }

    String id = stringValue(attrs, CommentDdbSchema.FIELD_ID);
    if (id == null || id.isBlank()) {
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    }

    return Comment.builder()
        .id(id)
        .postId(stringValue(attrs, CommentDdbSchema.FIELD_POST_ID))
        .commerceCatalogId(stringValue(attrs, CommentDdbSchema.FIELD_COMMERCE_CATALOG_ID))
        .rating(intValueOrNull(attrs, CommentDdbSchema.FIELD_RATING))
        .moderationStatus(stringValue(attrs, CommentDdbSchema.FIELD_MODERATION_STATUS))
        .moderationReason(stringValue(attrs, CommentDdbSchema.FIELD_MODERATION_REASON))
        .parentCommentId(stringValue(attrs, CommentDdbSchema.FIELD_PARENT_COMMENT_ID))
        .rootCommentId(stringValue(attrs, CommentDdbSchema.FIELD_ROOT_COMMENT_ID))
        .userSub(stringValue(attrs, CommentDdbSchema.FIELD_USER_SUB))
        .content(stringValue(attrs, CommentDdbSchema.FIELD_CONTENT))
        .replyCount(intValue(attrs, CommentDdbSchema.FIELD_REPLY_COUNT, 0))
        .reactionCount(intValue(attrs, CommentDdbSchema.FIELD_REACTION_COUNT, 0))
        .createdAt(instantEpochMillisValue(attrs, CommentDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(attrs, CommentDdbSchema.FIELD_UPDATED_AT))
        .ver(longValue(attrs, CommentDdbSchema.FIELD_VER))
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

  private static Integer intValueOrNull(Map<String, AttributeValue> item, String fieldName) {
    Long value = longValue(item, fieldName);
    return value == null ? null : Math.toIntExact(value);
  }

  private static Instant instantEpochMillisValue(Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }
}
