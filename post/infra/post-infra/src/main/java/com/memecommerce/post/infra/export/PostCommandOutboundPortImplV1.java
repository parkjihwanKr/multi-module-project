package com.memecommerce.post.infra.export;

import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.infra.constant.PostDdbConstants;
import com.memecommerce.post.infra.mapper.PostItemMapper;
import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class PostCommandOutboundPortImplV1 implements PostCommandOutboundPortV1 {
  private static final String VALUE_DELTA = ":delta";

  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public PostCommandOutboundPortImplV1(DynamoDbClient dynamoDbClient, String table) {
    if (dynamoDbClient == null) {
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
    if (table == null || table.isBlank()) {
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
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
    if (delta < 0) {
      values.put(PostDdbConstants.VALUE_ONE, PostItemMapper.longAttr(1L));
    }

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
    if (delta >= 0) {
      return exists;
    }
    return exists
        + " AND "
        + PostDdbConstants.NAME_REACTION_COUNT
        + " >= "
        + PostDdbConstants.VALUE_ONE;
  }

  private static Map<String, AttributeValue> pk(String postId) {
    if (postId == null || postId.isBlank()) {
      throw new PostCustomException(PostExceptionCode.NOT_FOUND);
    }
    return Map.of(PostDdbConstants.FIELD_ID, AttributeValue.fromS(postId));
  }
}
