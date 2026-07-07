package com.memecommerce.user.infra.ddb.support;

import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class UserRepositorySupport {
  private UserRepositorySupport(){}
  public static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new UserCustomException(UserExceptionCode.CONFLICT);
    }
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new UserCustomException(UserExceptionCode.CONFLICT);
    }
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String sub) {
    if (sub == null || sub.isBlank()) {
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);
    }
    return Map.of(UserDdbSchema.FIELD_SUB, AttributeValue.fromS(sub));
  }
}
