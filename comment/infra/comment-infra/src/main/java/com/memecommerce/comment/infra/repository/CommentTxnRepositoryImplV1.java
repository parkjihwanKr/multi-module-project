package com.memecommerce.comment.infra.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.ddb.constants.CommentDdbExpressions;
import com.memecommerce.comment.infra.ddb.constants.CommentDdbTokens;
import com.memecommerce.comment.infra.ddb.mapper.CommentItemMapper;
import com.memecommerce.comment.infra.ddb.schema.CommentDdbSchema;
import com.memecommerce.comment.infra.ddb.support.CommentRepositorySupport;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.repository.CommentTxnRepositoryV1;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class CommentTxnRepositoryImplV1 implements CommentTxnRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CommentValidator validator;

  public CommentTxnRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, CommentValidator validator) {
    this.dynamoDbClient = CommentRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CommentRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  @Override
  public void create(Comment comment) {
    validator.validateCreate(comment);

    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(CommentItemMapper.toItem(comment))
        .conditionExpression(CommentDdbExpressions.conditionAttributeNotExistsId())
        .expressionAttributeNames(
            Map.of(CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  @Override
  public void deleteById(String id) {
    validator.validateId(id);

    DeleteItemRequest request = DeleteItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(id))
        .build();

    dynamoDbClient.deleteItem(request);
  }

  @Override
  public void softDelete(SoftDeleteCommentCommand command, Instant now) {
    validator.validateSoftDelete(command, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(command.getId()))
        .updateExpression(CommentDdbExpressions.updateSoftDelete())
        .conditionExpression(CommentDdbExpressions.conditionAttributeExistsId())
        .expressionAttributeNames(
            Map.of(
                CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID,
                CommentDdbTokens.NAME_CONTENT, CommentDdbSchema.FIELD_CONTENT,
                CommentDdbTokens.NAME_UPDATED_AT, CommentDdbSchema.FIELD_UPDATED_AT,
                CommentDdbTokens.NAME_VER, CommentDdbSchema.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                CommentDdbTokens.VALUE_CONTENT, AttributeValue.fromS(command.getContent()),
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

  @Override
  public Comment patch(PatchCommentCommand command, Instant now) {
    validator.validatePatch(command, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(command.getId()))
        .updateExpression(CommentDdbExpressions.updatePatch())
        .conditionExpression(CommentDdbExpressions.conditionAttributeExistsId())
        .expressionAttributeNames(
            Map.of(
                CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID,
                CommentDdbTokens.NAME_CONTENT, CommentDdbSchema.FIELD_CONTENT,
                CommentDdbTokens.NAME_UPDATED_AT, CommentDdbSchema.FIELD_UPDATED_AT,
                CommentDdbTokens.NAME_VER, CommentDdbSchema.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                CommentDdbTokens.VALUE_CONTENT, AttributeValue.fromS(command.getContent()),
                CommentDdbTokens.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbTokens.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbTokens.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return CommentItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  @Override
  public void createReplyAndIncreaseReplyCount(Comment reply, Instant now) {
    validator.validateCreate(reply);
    validator.validateIdAndNow(reply.getParentCommentId(), now);

    TransactWriteItemsRequest request = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder()
                .put(replyPut(reply))
                .build(),
            TransactWriteItem.builder()
                .update(increaseReplyCountUpdate(reply.getParentCommentId(), 1, now))
                .build())
        .build();

    try {
      dynamoDbClient.transactWriteItems(request);
    } catch (TransactionCanceledException e) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  @Override
  public void deleteReplyAndDecreaseReplyCount(Comment reply, Instant now) {
    validator.validateCreate(reply);
    validator.validateIdAndNow(reply.getParentCommentId(), now);

    TransactWriteItemsRequest request = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder()
                .delete(Delete.builder()
                    .tableName(table)
                    .key(CommentRepositorySupport.pk(reply.getId()))
                    .conditionExpression(CommentDdbExpressions.conditionAttributeExistsId())
                    .expressionAttributeNames(
                        Map.of(CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID))
                    .build())
                .build(),
            TransactWriteItem.builder()
                .update(decreaseReplyCountUpdate(reply.getParentCommentId(), now))
                .build())
        .build();

    try {
      dynamoDbClient.transactWriteItems(request);
    } catch (TransactionCanceledException e) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  @Override
  public Comment patchReply(PatchReplyCommand command, Instant now) {
    validator.validatePatchReply(command, now);

    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(command.getId()))
        .updateExpression(CommentDdbExpressions.updatePatch())
        .conditionExpression(CommentDdbExpressions.conditionAttributeExistsId())
        .expressionAttributeNames(
            Map.of(
                CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID,
                CommentDdbTokens.NAME_CONTENT, CommentDdbSchema.FIELD_CONTENT,
                CommentDdbTokens.NAME_UPDATED_AT, CommentDdbSchema.FIELD_UPDATED_AT,
                CommentDdbTokens.NAME_VER, CommentDdbSchema.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                CommentDdbTokens.VALUE_CONTENT, AttributeValue.fromS(command.getContent()),
                CommentDdbTokens.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbTokens.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbTokens.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return CommentItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  @Override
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

  @Override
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

  private Put replyPut(Comment reply) {
    return Put.builder()
        .tableName(table)
        .item(CommentItemMapper.toItem(reply))
        .conditionExpression(CommentDdbExpressions.conditionAttributeNotExistsId())
        .expressionAttributeNames(
            Map.of(CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID))
        .build();
  }

  private Update increaseReplyCountUpdate(String commentId, int increment, Instant now) {
    return Update.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(commentId))
        .updateExpression(CommentDdbExpressions.updateIncreaseReplyCount())
        .conditionExpression(CommentDdbExpressions.conditionAttributeExistsId())
        .expressionAttributeNames(replyCountNames())
        .expressionAttributeValues(
            Map.of(
                CommentDdbTokens.VALUE_REPLY_COUNT_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbTokens.VALUE_REPLY_COUNT_INCREMENT,
                CommentItemMapper.longAttr((long) increment),
                CommentDdbTokens.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbTokens.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbTokens.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .build();
  }

  private Update decreaseReplyCountUpdate(String commentId, Instant now) {
    return Update.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(commentId))
        .updateExpression(CommentDdbExpressions.updateDecreaseReplyCount())
        .conditionExpression(CommentDdbExpressions.conditionCanDecreaseReplyCount())
        .expressionAttributeNames(replyCountNames())
        .expressionAttributeValues(
            Map.of(
                CommentDdbTokens.VALUE_REPLY_COUNT_DECREMENT,
                CommentItemMapper.longAttr(1L),
                CommentDdbTokens.VALUE_UPDATED_AT,
                CommentItemMapper.instantEpochMillisAttr(now),
                CommentDdbTokens.VALUE_VER_ZERO, CommentItemMapper.longAttr(0L),
                CommentDdbTokens.VALUE_VER_INCREMENT, CommentItemMapper.longAttr(1L)))
        .build();
  }

  private Map<String, String> replyCountNames() {
    return Map.of(
        CommentDdbTokens.NAME_ID, CommentDdbSchema.FIELD_ID,
        CommentDdbTokens.NAME_REPLY_COUNT, CommentDdbSchema.FIELD_REPLY_COUNT,
        CommentDdbTokens.NAME_UPDATED_AT, CommentDdbSchema.FIELD_UPDATED_AT,
        CommentDdbTokens.NAME_VER, CommentDdbSchema.FIELD_VER);
  }
}
