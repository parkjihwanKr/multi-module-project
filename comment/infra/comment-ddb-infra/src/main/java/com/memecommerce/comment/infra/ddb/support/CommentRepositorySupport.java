package com.memecommerce.comment.infra.ddb.support;

import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.infra.ddb.schema.CommentDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CommentRepositorySupport {
  private CommentRepositorySupport() {}

  public static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);

    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new CommentCustomException(CommentExceptionCode.CONFLICT);
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new CommentCustomException(CommentExceptionCode.NOT_FOUND);
    return Map.of(CommentDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}
