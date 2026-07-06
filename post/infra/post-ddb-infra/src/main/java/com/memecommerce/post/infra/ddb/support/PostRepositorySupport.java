package com.memecommerce.post.infra.ddb.support;

import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import com.memecommerce.post.infra.ddb.schema.PostDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class PostRepositorySupport {
  private PostRepositorySupport(){}

  public static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new PostCustomException(PostExceptionCode.CONFLICT);
    }
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank()) {
      throw new PostCustomException(PostExceptionCode.NOT_FOUND);
    }
    return Map.of(PostDdbConstants.FIELD_ID, AttributeValue.fromS(id));
  }
}
