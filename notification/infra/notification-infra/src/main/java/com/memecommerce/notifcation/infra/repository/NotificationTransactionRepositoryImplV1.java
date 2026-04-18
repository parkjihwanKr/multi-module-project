package com.memecommerce.notifcation.infra.repository;

import com.memecommerce.notifcation.domain.entity.NotificationStatus;
import com.memecommerce.notifcation.domain.exception.NotificationCustomException;
import com.memecommerce.notifcation.domain.exception.NotificationExceptionCode;
import com.memecommerce.notifcation.infra.constants.NotificationDdbConstants;
import com.memecommerce.notifcation.port.repository.NotificationTransactionRepositoryV1;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class NotificationTransactionRepositoryImplV1
    implements NotificationTransactionRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String notificationTable;

  public NotificationTransactionRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String notificationTable) {
    if (dynamoDbClient == null) {
      throw new NotificationCustomException(NotificationExceptionCode.NOT_CONNECT_DDB_TABLE);
    }
    if (notificationTable == null || notificationTable.isBlank()) {
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRE_DDB_TABLE);
    }
    this.dynamoDbClient = dynamoDbClient;
    this.notificationTable = notificationTable.trim();
  }

  @Override
  public boolean tryMarkProcessing(String notificationId, Instant now) {
    return transactStatusUpdate(
        notificationId,
        NotificationStatus.PENDING,
        NotificationStatus.PROCESSING,
        now,
        false
    );
  }

  @Override
  public boolean markDeliveredIfProcessing(String notificationId, Instant now) {
    return transactStatusUpdate(
        notificationId,
        NotificationStatus.PROCESSING,
        NotificationStatus.DELIVERED,
        now,
        true
    );
  }

  @Override
  public boolean markFailedIfProcessing(String notificationId, Instant now) {
    return transactStatusUpdate(
        notificationId,
        NotificationStatus.PROCESSING,
        NotificationStatus.FAILED,
        now,
        false
    );
  }

  @Override
  public boolean markReadIfUnread(String notificationId, Instant now) {
    if (notificationId == null || notificationId.isBlank()) return false;

    Instant effectiveNow = now == null ? Instant.now() : now;
    Update update = Update.builder()
        .tableName(notificationTable)
        .key(notificationKey(notificationId.trim()))
        .updateExpression(NotificationDdbConstants.SET_READ_AT_UPDATED_AT_NOW)
        .conditionExpression(NotificationDdbConstants.CONDITION_MARK_READ_IF_UNREAD)
        .expressionAttributeNames(readAttributeNames())
        .expressionAttributeValues(nowValues(effectiveNow))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    return execute(update);
  }

  @Override
  public boolean markCancelledIfDeleted(String notificationId, Instant now) {
    if (notificationId == null || notificationId.isBlank()) return false;

    Instant effectiveNow = now == null ? Instant.now() : now;
    Update update = Update.builder()
        .tableName(notificationTable)
        .key(notificationKey(notificationId.trim()))
        .updateExpression(NotificationDdbConstants.SET_STATUS_UPDATED_AT_NOW)
        .conditionExpression(NotificationDdbConstants.CONDITION_CANCELLED_IF_DELETED)
        .expressionAttributeNames(cancelledAttributeNames())
        .expressionAttributeValues(Map.of(
            NotificationDdbConstants.VALUE_TRUE, AttributeValue.fromBool(true),
            NotificationDdbConstants.VALUE_PENDING,
            AttributeValue.fromS(NotificationStatus.PENDING.getValue()),
            NotificationDdbConstants.VALUE_PROCESSING,
            AttributeValue.fromS(NotificationStatus.PROCESSING.getValue()),
            NotificationDdbConstants.VALUE_TARGET,
            AttributeValue.fromS(NotificationStatus.CANCELLED.getValue()),
            NotificationDdbConstants.VALUE_NOW,
            AttributeValue.fromN(Long.toString(effectiveNow.toEpochMilli()))
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    return execute(update);
  }

  private boolean transactStatusUpdate(
      String notificationId,
      NotificationStatus expected,
      NotificationStatus target,
      Instant now,
      boolean withDeliveredAt
  ) {
    if (notificationId == null || notificationId.isBlank()) return false;

    Instant effectiveNow = now == null ? Instant.now() : now;
    String updateExpression = withDeliveredAt
        ? NotificationDdbConstants.SET_STATUS_DATE_NOW
        : NotificationDdbConstants.SET_STATUS_UPDATED_AT_NOW;

    Update update = Update.builder()
        .tableName(notificationTable)
        .key(notificationKey(notificationId.trim()))
        .updateExpression(updateExpression)
        .conditionExpression(NotificationDdbConstants.CONDITION_STATUS_EQUALS_EXPECTED)
        .expressionAttributeNames(statusUpdateAttributeNames())
        .expressionAttributeValues(Map.of(
            NotificationDdbConstants.VALUE_EXPECTED, AttributeValue.fromS(expected.getValue()),
            NotificationDdbConstants.VALUE_TARGET, AttributeValue.fromS(target.getValue()),
            NotificationDdbConstants.VALUE_NOW,
            AttributeValue.fromN(Long.toString(effectiveNow.toEpochMilli()))
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    return execute(update);
  }

  private Map<String, AttributeValue> notificationKey(String notificationId) {
    return Map.of(
        NotificationDdbConstants.FIELD_ID,
        AttributeValue.fromS(notificationId));
  }

  private Map<String, String> statusUpdateAttributeNames() {
    return Map.of(
        NotificationDdbConstants.NAME_ID, NotificationDdbConstants.FIELD_ID,
        NotificationDdbConstants.NAME_STATUS, NotificationDdbConstants.FIELD_STATUS,
        NotificationDdbConstants.NAME_UPDATED_AT, NotificationDdbConstants.FIELD_UPDATED_AT,
        NotificationDdbConstants.NAME_DELIVERED_AT, NotificationDdbConstants.FIELD_DELIVERED_AT);
  }

  private Map<String, String> readAttributeNames() {
    return Map.of(
        NotificationDdbConstants.NAME_ID, NotificationDdbConstants.FIELD_ID,
        NotificationDdbConstants.NAME_READ_AT, NotificationDdbConstants.FIELD_READ_AT,
        NotificationDdbConstants.NAME_UPDATED_AT, NotificationDdbConstants.FIELD_UPDATED_AT);
  }

  private Map<String, String> cancelledAttributeNames() {
    return Map.of(
        NotificationDdbConstants.NAME_ID, NotificationDdbConstants.FIELD_ID,
        NotificationDdbConstants.NAME_STATUS, NotificationDdbConstants.FIELD_STATUS,
        NotificationDdbConstants.NAME_IS_DELETED, NotificationDdbConstants.FIELD_IS_DELETED,
        NotificationDdbConstants.NAME_UPDATED_AT, NotificationDdbConstants.FIELD_UPDATED_AT);
  }

  private Map<String, AttributeValue> nowValues(Instant now) {
    return Map.of(
        NotificationDdbConstants.VALUE_NOW,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
  }

  private boolean execute(Update update) {
    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(TransactWriteItem.builder().update(update).build())
              .build()
      );
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    } catch (TransactionCanceledException e) {
      return false;
    }
  }
}
