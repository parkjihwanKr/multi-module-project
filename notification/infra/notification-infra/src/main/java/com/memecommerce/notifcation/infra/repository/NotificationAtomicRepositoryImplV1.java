package com.memecommerce.notifcation.infra.repository;

import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.domain.exception.NotificationCustomException;
import com.memecommerce.notifcation.domain.exception.NotificationExceptionCode;
import com.memecommerce.notifcation.infra.mapper.CreateNotificationItemMapper;
import com.memecommerce.notifcation.infra.validator.NotificationValidator;
import com.memecommerce.notifcation.port.repository.NotificationAtomicRepositoryV1;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

@RequiredArgsConstructor
public class NotificationAtomicRepositoryImplV1 implements NotificationAtomicRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final NotificationValidator validator;

  @Override
  public void create(Notification notification) {
    validator.validateCreate(notification);
    dynamoDbClient.putItem(
        PutItemRequest.builder()
            .tableName(table)
            .conditionExpression("attribute_not_exists(#id)")
            .expressionAttributeNames(Map.of("#id", "id"))
            .item(CreateNotificationItemMapper.toItem(notification))
            .build()
    );
  }

  @Override
  public List<String> deleteBulk(List<String> idList, String sub) {
    if (idList == null || idList.isEmpty()) {
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "idList");
    }
    if (sub == null || sub.isBlank()) {
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "sub");
    }

    Instant now = Instant.now();
    List<String> deletedIds = new ArrayList<>();

    for (String id : idList) {
      if (id == null || id.isBlank()) continue;

      try {
        dynamoDbClient.updateItem(
            UpdateItemRequest.builder()
                .tableName(table)
                .key(Map.of("id", AttributeValue.fromS(id.trim())))
                .updateExpression(
                    "SET #isDeleted = :true, #deletedAt = :deletedAt, #updatedAt = :updatedAt")
                .conditionExpression(
                    "attribute_exists(#id) AND #sub = :sub "
                        + "AND (#isDeleted = :false OR attribute_not_exists(#isDeleted))")
                .expressionAttributeNames(Map.of(
                    "#id", "id",
                    "#sub", "sub",
                    "#isDeleted", "isDeleted",
                    "#deletedAt", "deletedAt",
                    "#updatedAt", "updatedAt"
                ))
                .expressionAttributeValues(Map.of(
                    ":sub", AttributeValue.fromS(sub.trim()),
                    ":true", AttributeValue.fromBool(true),
                    ":false", AttributeValue.fromBool(false),
                    ":deletedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())),
                    ":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli()))
                ))
                .build()
        );
        deletedIds.add(id.trim());
      } catch (ConditionalCheckFailedException e) {
        // 이미 삭제됐거나 소유자가 다른 알림은 무시한다.
      }
    }

    return deletedIds;
  }
}
