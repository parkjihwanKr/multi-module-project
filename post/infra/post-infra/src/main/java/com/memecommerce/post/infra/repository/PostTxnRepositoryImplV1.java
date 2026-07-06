package com.memecommerce.post.infra.repository;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.infra.ddb.schema.PostDdbConstants;
import com.memecommerce.post.infra.ddb.mapper.PostItemMapper;
import com.memecommerce.post.infra.ddb.support.PostRepositorySupport;
import com.memecommerce.post.infra.validator.PostValidator;
import com.memecommerce.post.port.repository.PostTxnRepositoryV1;
import com.memecommerce.post.port.usecase.command.PatchPostCommand;
import com.memecommerce.post.port.usecase.command.SoftDeleteOrRestoreCommand;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class PostTxnRepositoryImplV1 implements PostTxnRepositoryV1 {
  private static final String VALUE_DELTA = ":delta";

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final PostValidator validator;

  public PostTxnRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, PostValidator validator) {
    this.dynamoDbClient = PostRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = PostRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public void create(Post post) {
    validator.validCreate(post);

    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(PostItemMapper.toItem(post))
        .conditionExpression(PostDdbConstants.CONDITION_ID_NOT_EXISTS)
        .expressionAttributeNames(
            Map.of(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
  }

  @Override
  public void softDelete(SoftDeleteOrRestoreCommand command, Instant now) {
    validator.validSoftDeleteOrRestore(command, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(PostRepositorySupport.pk(command.getId()))
        .updateExpression(PostDdbConstants.SOFT_DELETE)
        .conditionExpression(PostDdbConstants.CONDITION_SOFT_DELETE)
        .expressionAttributeNames(softDeleteOrRestoreNames())
        .expressionAttributeValues(softDeleteValues(command, now))
        .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
  }

  @Override
  public void restore(SoftDeleteOrRestoreCommand command, Instant now) {
    validator.validSoftDeleteOrRestore(command, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(PostRepositorySupport.pk(command.getId()))
        .updateExpression(PostDdbConstants.RESTORE)
        .conditionExpression(PostDdbConstants.CONDITION_RESTORE)
        .expressionAttributeNames(softDeleteOrRestoreNames())
        .expressionAttributeValues(restoreValues(command, now))
        .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
  }

  @Override
  public Post patch(PatchPostCommand command, Instant now) {
    validator.validPatch(command, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(PostRepositorySupport.pk(command.getId()))
        .updateExpression(patchUpdateExpression(command))
        .conditionExpression(PostDdbConstants.CONDITION_UPDATE)
        .expressionAttributeNames(patchNames(command))
        .expressionAttributeValues(patchValues(command, now))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return PostItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
  }

  @Override
  public void increaseCommentCount(String postId) {
    updateCommentCount(postId, 1L);
  }

  @Override
  public void decreaseCommentCount(String postId) {
    updateCommentCount(postId, -1L);
  }

  @Override
  public void increaseReactionCount(String postId) {
    updateReactionCount(postId, 1L);
  }

  @Override
  public void decreaseReactionCount(String postId) {
    updateReactionCount(postId, -1L);
  }

  private Map<String, String> softDeleteOrRestoreNames() {
    Map<String, String> names = new HashMap<>();
    names.put(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID);
    names.put(PostDdbConstants.NAME_USER_SUB, PostDdbConstants.FIELD_USER_SUB);
    names.put(PostDdbConstants.NAME_DELETED, PostDdbConstants.FIELD_DELETED);
    names.put(PostDdbConstants.NAME_DELETED_AT, PostDdbConstants.FIELD_DELETED_AT);
    names.put(PostDdbConstants.NAME_UPDATED_AT, PostDdbConstants.FIELD_UPDATED_AT);
    names.put(PostDdbConstants.NAME_VER, PostDdbConstants.FIELD_VER);
    return names;
  }

  private Map<String, AttributeValue> softDeleteValues(
      SoftDeleteOrRestoreCommand command, Instant now) {
    Map<String, AttributeValue> values = commonSoftDeleteOrRestoreValues(command, now);
    values.put(PostDdbConstants.VALUE_DELETED, PostItemMapper.boolAttr(true));
    values.put(PostDdbConstants.VALUE_NOT_DELETED, PostItemMapper.boolAttr(false));
    return values;
  }

  private Map<String, AttributeValue> restoreValues(
      SoftDeleteOrRestoreCommand command, Instant now) {
    Map<String, AttributeValue> values = commonSoftDeleteOrRestoreValues(command, now);
    values.put(PostDdbConstants.VALUE_DELETED, PostItemMapper.boolAttr(true));
    values.put(PostDdbConstants.VALUE_NOT_DELETED, PostItemMapper.boolAttr(false));
    return values;
  }

  private Map<String, AttributeValue> commonSoftDeleteOrRestoreValues(
      SoftDeleteOrRestoreCommand command, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PostDdbConstants.VALUE_USER_SUB, PostItemMapper.stringAttr(command.getSub()));
    values.put(PostDdbConstants.VALUE_NOW, PostItemMapper.instantEpochMillisAttr(now));
    values.put(PostDdbConstants.VALUE_ONE, PostItemMapper.longAttr(1L));
    return values;
  }

  private String patchUpdateExpression(PatchPostCommand command) {
    List<String> set = new ArrayList<>();
    List<String> remove = new ArrayList<>();

    set.add(PostDdbConstants.NAME_UPDATED_AT + " = " + PostDdbConstants.VALUE_NOW);
    appendSetIfPresent(command.getTitle(), PostDdbConstants.NAME_TITLE, PostDdbConstants.VALUE_TITLE, set);
    appendSetIfPresent(command.getContent(), PostDdbConstants.NAME_CONTENT, PostDdbConstants.VALUE_CONTENT, set);
    appendSetIfPresent(command.getType(), PostDdbConstants.NAME_TYPE, PostDdbConstants.VALUE_TYPE, set);

    if (command.getAccessLevel() != null) {
      set.add(PostDdbConstants.NAME_ACCESS_LEVEL + " = " + PostDdbConstants.VALUE_ACCESS_LEVEL);
    }

    if (command.getImageKeyList() != null) {
      set.add(PostDdbConstants.NAME_IMAGE_KEY_LIST + " = " + PostDdbConstants.VALUE_IMAGE_KEY_LIST);
      if (command.getRepresentativeImageKey() == null) {
        remove.add(PostDdbConstants.NAME_REPRESENTATIVE_IMAGE_KEY);
      } else {
        set.add(
            PostDdbConstants.NAME_REPRESENTATIVE_IMAGE_KEY
                + " = "
                + PostDdbConstants.VALUE_REPRESENTATIVE_IMAGE_KEY);
      }
    }

    if (command.getPinned() != null) {
      set.add(PostDdbConstants.NAME_PINNED + " = " + PostDdbConstants.VALUE_PINNED);
      if (Boolean.TRUE.equals(command.getPinned())) {
        set.add(PostDdbConstants.NAME_FIXED_INDEX_KEY + " = " + PostDdbConstants.VALUE_FIXED_INDEX_KEY);
        set.add(PostDdbConstants.NAME_FIXED_UNTIL + " = " + PostDdbConstants.VALUE_FIXED_UNTIL);
      } else {
        remove.add(PostDdbConstants.NAME_FIXED_INDEX_KEY);
        remove.add(PostDdbConstants.NAME_FIXED_UNTIL);
      }
    }

    StringBuilder expression = new StringBuilder("SET ");
    expression.append(String.join(", ", set));
    if (!remove.isEmpty()) {
      expression.append(" REMOVE ").append(String.join(", ", remove));
    }
    expression.append(" ADD ")
        .append(PostDdbConstants.NAME_VER)
        .append(" ")
        .append(PostDdbConstants.VALUE_ONE);
    return expression.toString();
  }

  private Map<String, String> patchNames(PatchPostCommand command) {
    Map<String, String> names = new HashMap<>();
    names.put(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID);
    names.put(PostDdbConstants.NAME_USER_SUB, PostDdbConstants.FIELD_USER_SUB);
    names.put(PostDdbConstants.NAME_DELETED, PostDdbConstants.FIELD_DELETED);
    names.put(PostDdbConstants.NAME_UPDATED_AT, PostDdbConstants.FIELD_UPDATED_AT);
    names.put(PostDdbConstants.NAME_VER, PostDdbConstants.FIELD_VER);

    if (command.getTitle() != null) {
      names.put(PostDdbConstants.NAME_TITLE, PostDdbConstants.FIELD_TITLE);
    }
    if (command.getContent() != null) {
      names.put(PostDdbConstants.NAME_CONTENT, PostDdbConstants.FIELD_CONTENT);
    }
    if (command.getType() != null) {
      names.put(PostDdbConstants.NAME_TYPE, PostDdbConstants.FIELD_TYPE);
    }
    if (command.getAccessLevel() != null) {
      names.put(PostDdbConstants.NAME_ACCESS_LEVEL, PostDdbConstants.FIELD_ACCESS_LEVEL);
    }
    if (command.getImageKeyList() != null) {
      names.put(PostDdbConstants.NAME_IMAGE_KEY_LIST, PostDdbConstants.FIELD_IMAGE_KEY_LIST);
      names.put(
          PostDdbConstants.NAME_REPRESENTATIVE_IMAGE_KEY,
          PostDdbConstants.FIELD_REPRESENTATIVE_IMAGE_KEY);
    }
    if (command.getPinned() != null) {
      names.put(PostDdbConstants.NAME_PINNED, PostDdbConstants.FIELD_PINNED);
      names.put(PostDdbConstants.NAME_FIXED_INDEX_KEY, PostDdbConstants.FIELD_FIXED_INDEX_KEY);
      names.put(PostDdbConstants.NAME_FIXED_UNTIL, PostDdbConstants.FIELD_FIXED_UNTIL);
    }
    return names;
  }

  private Map<String, AttributeValue> patchValues(PatchPostCommand command, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(PostDdbConstants.VALUE_USER_SUB, PostItemMapper.stringAttr(command.getUserSub()));
    values.put(PostDdbConstants.VALUE_NOT_DELETED, PostItemMapper.boolAttr(false));
    values.put(PostDdbConstants.VALUE_NOW, PostItemMapper.instantEpochMillisAttr(now));
    values.put(PostDdbConstants.VALUE_ONE, PostItemMapper.longAttr(1L));

    putStringValue(command.getTitle(), PostDdbConstants.VALUE_TITLE, values);
    putStringValue(command.getContent(), PostDdbConstants.VALUE_CONTENT, values);
    putStringValue(command.getType(), PostDdbConstants.VALUE_TYPE, values);

    if (command.getAccessLevel() != null) {
      values.put(
          PostDdbConstants.VALUE_ACCESS_LEVEL,
          PostItemMapper.stringAttr(command.getAccessLevel().getCode()));
    }

    if (command.getImageKeyList() != null) {
      values.put(
          PostDdbConstants.VALUE_IMAGE_KEY_LIST,
          PostItemMapper.stringListAttr(command.getImageKeyList()));
      putStringValue(
          command.getRepresentativeImageKey(),
          PostDdbConstants.VALUE_REPRESENTATIVE_IMAGE_KEY,
          values);
    }

    if (command.getPinned() != null) {
      values.put(PostDdbConstants.VALUE_PINNED, PostItemMapper.boolAttr(command.getPinned()));
      if (Boolean.TRUE.equals(command.getPinned())) {
        values.put(
            PostDdbConstants.VALUE_FIXED_INDEX_KEY,
            PostItemMapper.stringAttr(PostDdbConstants.FIXED_INDEX_KEY_VALUE));
        values.put(
            PostDdbConstants.VALUE_FIXED_UNTIL,
            PostItemMapper.instantEpochMillisAttr(now.plus(14, ChronoUnit.DAYS)));
      }
    }
    return values;
  }

  private static void appendSetIfPresent(
      String value, String name, String placeholder, List<String> set) {
    if (value != null) set.add(name + " = " + placeholder);
  }

  private static void putStringValue(
      String value, String placeholder, Map<String, AttributeValue> values) {
    if (value != null) values.put(placeholder, PostItemMapper.stringAttr(value));
  }

  private void updateCommentCount(String postId, long delta) {
    Map<String, String> names = new HashMap<>();
    names.put(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID);
    names.put(PostDdbConstants.NAME_COMMENT_COUNT, PostDdbConstants.FIELD_COMMENT_COUNT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(VALUE_DELTA, PostItemMapper.longAttr(delta));

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(postId))
        .updateExpression("ADD " + PostDdbConstants.NAME_COMMENT_COUNT + " " + VALUE_DELTA)
        .conditionExpression("attribute_exists(" + PostDdbConstants.NAME_ID + ")")
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PostCustomException(PostExceptionCode.NOT_FOUND);
    }
  }

  private void updateReactionCount(String postId, long delta) {
    Map<String, String> names = new HashMap<>();
    names.put(PostDdbConstants.NAME_ID, PostDdbConstants.FIELD_ID);
    names.put(PostDdbConstants.NAME_REACTION_COUNT, PostDdbConstants.FIELD_REACTION_COUNT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(VALUE_DELTA, PostItemMapper.longAttr(delta));
    if (delta < 0)
      values.put(PostDdbConstants.VALUE_ONE, PostItemMapper.longAttr(1L));

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(pk(postId))
        .updateExpression("ADD " + PostDdbConstants.NAME_REACTION_COUNT + " " + VALUE_DELTA)
        .conditionExpression(reactionCountCondition(delta))
        .expressionAttributeNames(names)
        .expressionAttributeValues(values)
        .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException ccfe) {
      throw new PostCustomException(PostExceptionCode.NOT_FOUND);
    }
  }

  private static String reactionCountCondition(long delta) {
    String exists = "attribute_exists(" + PostDdbConstants.NAME_ID + ")";
    if (delta >= 0) return exists;

    return exists
        + " AND "
        + PostDdbConstants.NAME_REACTION_COUNT
        + " >= "
        + PostDdbConstants.VALUE_ONE;
  }

  private static Map<String, AttributeValue> pk(String postId) {
    if (postId == null || postId.isBlank())
      throw new PostCustomException(PostExceptionCode.NOT_FOUND);
    return Map.of(PostDdbConstants.FIELD_ID, AttributeValue.fromS(postId));
  }
}
