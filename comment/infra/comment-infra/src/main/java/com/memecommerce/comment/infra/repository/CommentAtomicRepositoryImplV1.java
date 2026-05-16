package com.memecommerce.comment.infra.repository;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.constant.CommentDdbConstants;
import com.memecommerce.comment.infra.mapper.CommentItemMapper;
import com.memecommerce.comment.infra.validator.CommentValidator;
import com.memecommerce.comment.port.repository.CommentAtomicRepositoryV1;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class CommentAtomicRepositoryImplV1 implements CommentAtomicRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CommentValidator validator;

  public CommentAtomicRepositoryImplV1(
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
        .conditionExpression(CommentDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .expressionAttributeNames(
            Map.of(CommentDdbConstants.NAME_ID, CommentDdbConstants.FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException e) {
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    }
  }

  @Override
  public void deleteById(String id) {
    DeleteItemRequest request = DeleteItemRequest.builder()
        .tableName(table)
        .key(CommentRepositorySupport.pk(id))
        .build();

    dynamoDbClient.deleteItem(request);
  }
}
