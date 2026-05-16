package com.memecommerce.comment.infra.repository;

import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.constant.CommentDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

final class CommentRepositorySupport {
  private CommentRepositorySupport() {}

  static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);

    return table;
  }

  static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    return dynamoDbClient;
  }

  static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    return Map.of(CommentDdbConstants.FIELD_ID, AttributeValue.fromS(id));
  }
}
