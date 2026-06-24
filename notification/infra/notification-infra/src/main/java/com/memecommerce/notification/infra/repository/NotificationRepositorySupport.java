package com.memecommerce.notification.infra.repository;

import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;
import com.memecommerce.notification.infra.constants.NotificationDdbConstants;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

final class NotificationRepositorySupport {
  private NotificationRepositorySupport(){}
  static String requireTable(String table) {
    if (table == null || table.isBlank()) {
      throw new NotificationCustomException(NotificationExceptionCode.CONFLICT);
    }
    return table;
  }

  static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new NotificationCustomException(NotificationExceptionCode.CONFLICT);
    }
    return dynamoDbClient;
  }

  static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank()) {
      throw new NotificationCustomException(NotificationExceptionCode.NOT_FOUND);
    }
    return Map.of(NotificationDdbConstants.FIELD_ID, AttributeValue.fromS(id));
  }
}
