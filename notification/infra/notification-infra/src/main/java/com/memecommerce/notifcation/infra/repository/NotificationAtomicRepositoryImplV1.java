package com.memecommerce.notifcation.infra.repository;

import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.domain.exception.NotificationCustomException;
import com.memecommerce.notifcation.domain.exception.NotificationExceptionCode;
import com.memecommerce.notifcation.infra.constants.NotificationDdbConstants;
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
            .conditionExpression(NotificationDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .expressionAttributeNames(Map.of(
                NotificationDdbConstants.NAME_ID,
                NotificationDdbConstants.FIELD_ID))
            .item(CreateNotificationItemMapper.toItem(notification))
            .build()
    );
  }

  @Override
  public List<String> deleteBulk(List<String> idList, String sub) {
    validateDeleteBulkArguments(idList, sub);

    Instant now = Instant.now();
    String normalizedSub = sub.trim();
    List<String> deletedIds = new ArrayList<>();

    for (String id : idList) {
      String normalizedId = normalizeId(id);
      if (normalizedId == null) continue;

      try {
        dynamoDbClient.updateItem(buildSoftDeleteRequest(normalizedId, normalizedSub, now));
        deletedIds.add(normalizedId);
      } catch (ConditionalCheckFailedException e) {
        // 이미 삭제됐거나 소유자가 다른 알림은 무시한다.
      }
    }

    return deletedIds;
  }

  private void validateDeleteBulkArguments(List<String> idList, String sub) {
    if (idList == null || idList.isEmpty()) {
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "idList");
    }
    if (sub == null || sub.isBlank()) {
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "sub");
    }
  }

  private String normalizeId(String id) {
    if (id == null || id.isBlank()) return null;
    return id.trim();
  }

  private UpdateItemRequest buildSoftDeleteRequest(String notificationId, String sub, Instant now) {
    return UpdateItemRequest.builder()
        .tableName(table)
        .key(notificationKey(notificationId))
        .updateExpression(NotificationDdbConstants.SET_SOFT_DELETE_NOW)
        .conditionExpression(NotificationDdbConstants.CONDITION_SOFT_DELETE_BY_SUB)
        .expressionAttributeNames(softDeleteAttributeNames())
        .expressionAttributeValues(softDeleteAttributeValues(sub, now))
        .build();
  }

  private Map<String, AttributeValue> notificationKey(String notificationId) {
    return Map.of(
        NotificationDdbConstants.FIELD_ID,
        AttributeValue.fromS(notificationId));
  }

  private Map<String, String> softDeleteAttributeNames() {
    return Map.of(
        NotificationDdbConstants.NAME_ID, NotificationDdbConstants.FIELD_ID,
        NotificationDdbConstants.NAME_SUB, NotificationDdbConstants.FIELD_SUB,
        NotificationDdbConstants.NAME_IS_DELETED, NotificationDdbConstants.FIELD_IS_DELETED,
        NotificationDdbConstants.NAME_DELETED_AT, NotificationDdbConstants.FIELD_DELETED_AT,
        NotificationDdbConstants.NAME_UPDATED_AT, NotificationDdbConstants.FIELD_UPDATED_AT);
  }

  private Map<String, AttributeValue> softDeleteAttributeValues(String sub, Instant now) {
    String epochMillis = Long.toString(now.toEpochMilli());
    return Map.of(
        NotificationDdbConstants.VALUE_SUB, AttributeValue.fromS(sub),
        NotificationDdbConstants.VALUE_TRUE, AttributeValue.fromBool(true),
        NotificationDdbConstants.VALUE_FALSE, AttributeValue.fromBool(false),
        NotificationDdbConstants.VALUE_DELETED_AT, AttributeValue.fromN(epochMillis),
        NotificationDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromN(epochMillis));
  }
}
