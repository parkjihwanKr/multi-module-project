package com.memecommerce.post.infra.ddb.mapper;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.domain.entity.PostStatus;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.infra.ddb.schema.PostDdbConstants;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PostItemMapper {
  private PostItemMapper(){}

  public static Map<String, AttributeValue> toItem(Post post) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, PostDdbConstants.FIELD_ID, post.getId());
    putString(item, PostDdbConstants.FIELD_USER_SUB, post.getUserSub());
    putString(item, PostDdbConstants.FIELD_TITLE, post.getTitle());
    putString(item, PostDdbConstants.FIELD_CONTENT, post.getContent());
    putString(item, PostDdbConstants.FIELD_TYPE, post.getType());
    putString(
        item,
        PostDdbConstants.FIELD_STATUS,
        (post.getStatus() == null ? PostStatus.PUBLISHED : post.getStatus()).getCode());
    putString(
        item,
        PostDdbConstants.FIELD_ACCESS_LEVEL,
        (post.getAccessLevel() == null ? PostAccessLevel.PUBLIC : post.getAccessLevel()).getCode());
    putStringList(item, PostDdbConstants.FIELD_IMAGE_KEY_LIST, post.getImageKeyList());
    putString(
        item,
        PostDdbConstants.FIELD_REPRESENTATIVE_IMAGE_KEY,
        post.getRepresentativeImageKey());
    putLong(item, PostDdbConstants.FIELD_COMMENT_COUNT, (long) post.getCommentCount());
    putLong(item, PostDdbConstants.FIELD_REACTION_COUNT, (long) post.getReactionCount());
    putBoolean(item, PostDdbConstants.FIELD_PINNED, post.isPinned());
    putString(item, PostDdbConstants.FIELD_FIXED_INDEX_KEY, post.getFixedIndexKey());
    putInstant(item, PostDdbConstants.FIELD_FIXED_UNTIL, post.getFixedUntil());
    putBoolean(item, PostDdbConstants.FIELD_DELETED, post.isDeleted());
    putInstant(item, PostDdbConstants.FIELD_CREATED_AT, post.getCreatedAt());
    putInstant(item, PostDdbConstants.FIELD_UPDATED_AT, post.getUpdatedAt());
    putInstant(item, PostDdbConstants.FIELD_DELETED_AT, post.getDeletedAt());
    putLong(item, PostDdbConstants.FIELD_VER, post.getVer());
    return item;
  }

  public static Post toDomain(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty()) {
      throw new PostCustomException(PostExceptionCode.NOT_FOUND);
    }

    String id = stringValue(attrs, PostDdbConstants.FIELD_ID);
    if (id == null || id.isBlank()) {
      throw new PostCustomException(PostExceptionCode.NOT_FOUND);
    }

    return Post.Builder.builder()
        .id(id)
        .userSub(stringValue(attrs, PostDdbConstants.FIELD_USER_SUB))
        .title(stringValue(attrs, PostDdbConstants.FIELD_TITLE))
        .content(stringValue(attrs, PostDdbConstants.FIELD_CONTENT))
        .type(stringValue(attrs, PostDdbConstants.FIELD_TYPE))
        .status(PostStatus.from(stringValue(attrs, PostDdbConstants.FIELD_STATUS)))
        .accessLevel(PostAccessLevel.from(stringValue(attrs, PostDdbConstants.FIELD_ACCESS_LEVEL)))
        .imageKeyList(stringListValue(attrs, PostDdbConstants.FIELD_IMAGE_KEY_LIST))
        .representativeImageKey(
            stringValue(attrs, PostDdbConstants.FIELD_REPRESENTATIVE_IMAGE_KEY))
        .commentCount(intValue(attrs, PostDdbConstants.FIELD_COMMENT_COUNT, 0))
        .reactionCount(intValue(attrs, PostDdbConstants.FIELD_REACTION_COUNT, 0))
        .pinned(boolValue(attrs, PostDdbConstants.FIELD_PINNED, false))
        .fixedIndexKey(stringValue(attrs, PostDdbConstants.FIELD_FIXED_INDEX_KEY))
        .fixedUntil(instantEpochMillisValue(attrs, PostDdbConstants.FIELD_FIXED_UNTIL))
        .deleted(boolValue(attrs, PostDdbConstants.FIELD_DELETED, false))
        .createdAt(instantEpochMillisValue(attrs, PostDdbConstants.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(attrs, PostDdbConstants.FIELD_UPDATED_AT))
        .deletedAt(instantEpochMillisValue(attrs, PostDdbConstants.FIELD_DELETED_AT))
        .ver(longValue(attrs, PostDdbConstants.FIELD_VER))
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

  public static AttributeValue boolAttr(Boolean value) {
    return value == null ? null : AttributeValue.fromBool(value);
  }

  public static AttributeValue stringListAttr(List<String> values) {
    if (values == null) return null;

    List<AttributeValue> list = values.stream()
        .filter(value -> value != null && !value.isBlank())
        .map(AttributeValue::fromS)
        .toList();
    return AttributeValue.fromL(list);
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

  private static void putBoolean(Map<String, AttributeValue> item, String fieldName, Boolean value) {
    AttributeValue attr = boolAttr(value);
    if (attr != null) item.put(fieldName, attr);
  }

  private static void putStringList(
      Map<String, AttributeValue> item, String fieldName, List<String> values) {
    AttributeValue attr = stringListAttr(values);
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

  private static boolean boolValue(
      Map<String, AttributeValue> item, String fieldName, boolean defaultValue) {
    AttributeValue attr = item.get(fieldName);
    if (attr == null || attr.bool() == null) return defaultValue;
    return attr.bool();
  }

  private static Instant instantEpochMillisValue(Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  private static List<String> stringListValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attr = item.get(fieldName);
    if (attr == null || attr.l() == null) return List.of();

    List<String> values = new ArrayList<>();
    for (AttributeValue entry : attr.l()) {
      if (entry == null || entry.s() == null) continue;
      values.add(entry.s());
    }
    return values;
  }
}
