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
    if (dynamoDbClient == null)
      throw new NotificationCustomException(NotificationExceptionCode.NOT_CONNECT_DDB_TABLE);
    if (notificationTable == null || notificationTable.isBlank())
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRE_DDB_TABLE);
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
        .key(Map.of("id", AttributeValue.fromS(notificationId.trim())))
        .updateExpression("SET #readAt = :now, #updatedAt = :now")
        .conditionExpression("attribute_exists(#id) AND attribute_not_exists(#readAt)")
        .expressionAttributeNames(Map.of(
            "#id", "id",
            "#readAt", "readAt",
            "#updatedAt", "updatedAt"
        ))
        .expressionAttributeValues(Map.of(
            ":now", AttributeValue.fromN(Long.toString(effectiveNow.toEpochMilli()))
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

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

  @Override
  public boolean markCancelledIfDeleted(String notificationId, Instant now) {
    if (notificationId == null || notificationId.isBlank()) return false;

    Instant effectiveNow = now == null ? Instant.now() : now;
    Update update = Update.builder()
        .tableName(notificationTable)
        .key(Map.of("id", AttributeValue.fromS(notificationId.trim())))
        .updateExpression("SET #status = :target, #updatedAt = :now")
        .conditionExpression(
            "attribute_exists(#id) AND #isDeleted = :true "
                + "AND (#status = :pending OR #status = :processing)")
        .expressionAttributeNames(Map.of(
            "#id", "id",
            "#status", "status",
            "#isDeleted", "isDeleted",
            "#updatedAt", "updatedAt"
        ))
        .expressionAttributeValues(Map.of(
            ":true", AttributeValue.fromBool(true),
            ":pending", AttributeValue.fromS(NotificationStatus.PENDING.getValue()),
            ":processing", AttributeValue.fromS(NotificationStatus.PROCESSING.getValue()),
            ":target", AttributeValue.fromS(NotificationStatus.CANCELLED.getValue()),
            ":now", AttributeValue.fromN(Long.toString(effectiveNow.toEpochMilli()))
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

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
        .key(Map.of("id", AttributeValue.fromS(notificationId.trim())))
        .updateExpression(updateExpression)
        .conditionExpression("attribute_exists(#id) AND #status = :expected")
        .expressionAttributeNames(Map.of(
            "#id", "id",
            "#status", "status",
            "#updatedAt", "updatedAt",
            "#deliveredAt", "deliveredAt"
        ))
        .expressionAttributeValues(Map.of(
            ":expected", AttributeValue.fromS(expected.getValue()),
            ":target", AttributeValue.fromS(target.getValue()),
            ":now", AttributeValue.fromN(Long.toString(effectiveNow.toEpochMilli()))
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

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
