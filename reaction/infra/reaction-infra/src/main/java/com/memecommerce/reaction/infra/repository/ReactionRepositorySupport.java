package com.memecommerce.reaction.infra.repository;

import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.infra.constants.ReactionDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class ReactionRepositorySupport {
  private ReactionRepositorySupport(){}

  static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new ReactionCustomException(ReactionExceptionCode.REQUIRED_TABLE);
    }
    return table;
  }

  static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new ReactionCustomException(ReactionExceptionCode.REQUIRED_DYNAMO_CLIENT);
    }
    return dynamoDbClient;
  }

  static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank()) {
      throw new ReactionCustomException(ReactionExceptionCode.NOT_FOUND);
    }
    return Map.of(ReactionDdbConstants.FIELD_ID, AttributeValue.fromS(id));
  }
}
