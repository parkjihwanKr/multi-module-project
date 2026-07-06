package com.memecommerce.comment.infra.export.infra.repository;

import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.ddb.constants.CommentDdbExpressions;
import com.memecommerce.comment.infra.ddb.constants.CommentDdbTokens;
import com.memecommerce.comment.infra.ddb.mapper.CommentItemMapper;
import com.memecommerce.comment.infra.ddb.schema.CommentDdbSchema;
import com.memecommerce.comment.infra.ddb.support.CommentRepositorySupport;
import com.memecommerce.comment.infra.export.infra.validator.CommentOutboundValidator;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class CommentCommandOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CommentOutboundValidator validator;

  public CommentCommandOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      CommentOutboundValidator validator) {
    this.dynamoDbClient = CommentRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CommentRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public void increaseReactionCount(String id, Instant now) {
    validator.validateIdAndNow(id, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(id))
        .updateExpression(CommentDdbExpressions.updateIncreaseReactionCount())
        .conditionExpression(CommentDdbExpressions.conditionAttributeExistsId())
        .expressionAttributeNames(
            Map.of(
                CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID,
                CommentDdbTokens.NAME_REACTION_COUNT,
                CommentDdbSchema.FIELD_REACTION_COUNT,
                CommentDdbTokens.NAME_UPDATED_AT, CommentDdbSchema.FIELD_UPDATED_AT,
                CommentDdbTokens.NAME_VER, CommentDdbSchema.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                CommentDdbTokens.VALUE_REACTION_COUNT_ZERO,
                CommentItemMapper.longAttr(0L),
                CommentDdbTokens.VALUE_REACTION_COUNT_INCREMENT,
                CommentItemMapper.longAttr(1L),
                CommentDdbTokens.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbTokens.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbTokens.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  public void decreaseReactionCount(String id, Instant now) {
    validator.validateIdAndNow(id, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(id))
        .updateExpression(CommentDdbExpressions.updateDecreaseReactionCount())
        .conditionExpression(CommentDdbExpressions.conditionCanDecreaseReactionCount())
        .expressionAttributeNames(
            Map.of(
                CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID,
                CommentDdbTokens.NAME_REACTION_COUNT,
                CommentDdbSchema.FIELD_REACTION_COUNT,
                CommentDdbTokens.NAME_UPDATED_AT, CommentDdbSchema.FIELD_UPDATED_AT,
                CommentDdbTokens.NAME_VER, CommentDdbSchema.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                CommentDdbTokens.VALUE_REACTION_COUNT_DECREMENT,
                CommentItemMapper.longAttr(1L),
                CommentDdbTokens.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbTokens.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbTokens.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .build();

    try {
      dynamoDbClient.updateItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }
}
