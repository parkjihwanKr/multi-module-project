package com.memecommerce.notification.infra.consumer.event.validator;

import com.memecommerce.notification.domain.entity.Notification;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class NotificationConsumerEventValidator {

  public DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new IllegalArgumentException("dynamoDbClient is required");
    }
    return dynamoDbClient;
  }

  public String requireTable(String fieldName, String table) {
    if (table == null || table.isBlank()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }
    return table.trim();
  }

  public void requireId(String fieldName, String id) {
    if (id == null || id.isBlank()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }
  }

  public void requireNotification(Notification notification) {
    if (notification == null || notification.getId() == null || notification.getId().isBlank()) {
      throw new IllegalArgumentException("notification is required");
    }
  }
}
