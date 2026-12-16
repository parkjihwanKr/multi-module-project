package com.memecommerce.notification.infra.repository;

import com.memecommerce.notification.domain.entity.NotificationStatus;
import com.memecommerce.notification.infra.constants.NotificationDdbConstants;
import com.memecommerce.notification.port.repository.NotificationTransactionRepositoryV1;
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
  private final String table;

  public NotificationTransactionRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient
        = NotificationRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = NotificationRepositorySupport.requireTable(table);
  }

  @Override
  public boolean tryMarkProcessing(String notificationId, Instant now) {
    // 1) PENDING 상태의 알림을 PROCESSING 상태로 선점한다.
    return transactStatusUpdate(
        notificationId, NotificationStatus.PENDING,
        NotificationStatus.PROCESSING, now, false);
  }

  @Override
  public boolean markDeliveredIfProcessing(String notificationId, Instant now) {
    // 1) PROCESSING 상태의 알림을 DELIVERED 상태로 변경한다.
    return transactStatusUpdate(
        notificationId, NotificationStatus.PROCESSING,
        NotificationStatus.DELIVERED, now, true);
  }

  @Override
  public boolean markFailedIfProcessing(String notificationId, Instant now) {
    // 1) PROCESSING 상태의 알림을 FAILED 상태로 변경한다.
    return transactStatusUpdate(
        notificationId, NotificationStatus.PROCESSING,
        NotificationStatus.FAILED, now, false);
  }

  @Override
  public boolean markReadIfUnread(String notificationId, Instant now) {
    // 1) 알림 ID가 없으면 읽음 처리 대상이 아니므로 false를 반환한다.
    if (notificationId == null || notificationId.isBlank()) return false;

    // 2) 요청 시간이 없으면 현재 시간을 사용한다.
    Instant effectiveNow = now == null ? Instant.now() : now;

    // 3) 아직 읽지 않은 알림에만 readAt과 updatedAt을 기록한다.
    Update update = Update.builder()
        .tableName(table)
        .key(notificationKey(notificationId.trim()))
        .updateExpression(NotificationDdbConstants.SET_READ_AT_UPDATED_AT_NOW)
        .conditionExpression(NotificationDdbConstants.CONDITION_MARK_READ_IF_UNREAD)
        .expressionAttributeNames(readAttributeNames())
        .expressionAttributeValues(nowValues(effectiveNow))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 4) 조건부 트랜잭션 Update를 실행하고 성공 여부를 반환한다.
    return execute(update);
  }

  @Override
  public boolean markCancelledIfDeleted(String notificationId, Instant now) {
    // 1) 알림 ID가 없으면 취소 처리 대상이 아니므로 false를 반환한다.
    if (notificationId == null || notificationId.isBlank()) return false;

    // 2) 요청 시간이 없으면 현재 시간을 사용한다.
    Instant effectiveNow = now == null ? Instant.now() : now;

    // 3) 삭제 처리된 PENDING/PROCESSING 알림만 CANCELLED 상태로 변경한다.
    Update update = Update.builder()
        .tableName(table)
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

    // 4) 조건부 트랜잭션 Update를 실행하고 성공 여부를 반환한다.
    return execute(update);
  }

  private boolean transactStatusUpdate(
      String notificationId,
      NotificationStatus expected,
      NotificationStatus target,
      Instant now,
      boolean withDeliveredAt
  ) {
    // 1) 알림 ID가 없으면 상태 전이 대상이 아니므로 false를 반환한다.
    if (notificationId == null || notificationId.isBlank()) return false;

    // 2) 요청 시간이 없으면 현재 시간을 사용한다.
    Instant effectiveNow = now == null ? Instant.now() : now;

    // 3) DELIVERED 전이 여부에 따라 deliveredAt 기록 여부를 결정한다.
    String updateExpression = withDeliveredAt
        ? NotificationDdbConstants.SET_STATUS_DATE_NOW
        : NotificationDdbConstants.SET_STATUS_UPDATED_AT_NOW;

    // 4) 현재 상태가 기대 상태와 일치할 때만 목표 상태로 변경한다.
    Update update = Update.builder()
        .tableName(table)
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

    // 5) 조건부 트랜잭션 Update를 실행하고 성공 여부를 반환한다.
    return execute(update);
  }

  private Map<String, AttributeValue> notificationKey(String notificationId) {
    // 1) Notification 단건 갱신에 사용할 Primary Key를 구성한다.
    return Map.of(
        NotificationDdbConstants.FIELD_ID,
        AttributeValue.fromS(notificationId));
  }

  private Map<String, String> statusUpdateAttributeNames() {
    // 1) 상태 전이 UpdateExpression에서 사용할 필드명 매핑을 구성한다.
    return Map.of(
        NotificationDdbConstants.NAME_ID, NotificationDdbConstants.FIELD_ID,
        NotificationDdbConstants.NAME_STATUS, NotificationDdbConstants.FIELD_STATUS,
        NotificationDdbConstants.NAME_UPDATED_AT, NotificationDdbConstants.FIELD_UPDATED_AT,
        NotificationDdbConstants.NAME_DELIVERED_AT, NotificationDdbConstants.FIELD_DELIVERED_AT);
  }

  private Map<String, String> readAttributeNames() {
    // 1) 읽음 처리 UpdateExpression에서 사용할 필드명 매핑을 구성한다.
    return Map.of(
        NotificationDdbConstants.NAME_ID, NotificationDdbConstants.FIELD_ID,
        NotificationDdbConstants.NAME_READ_AT, NotificationDdbConstants.FIELD_READ_AT,
        NotificationDdbConstants.NAME_IS_READ, NotificationDdbConstants.FIELD_IS_READ,
        NotificationDdbConstants.NAME_UPDATED_AT, NotificationDdbConstants.FIELD_UPDATED_AT);
  }

  private Map<String, String> cancelledAttributeNames() {
    // 1) 삭제 알림 취소 처리 UpdateExpression에서 사용할 필드명 매핑을 구성한다.
    return Map.of(
        NotificationDdbConstants.NAME_ID, NotificationDdbConstants.FIELD_ID,
        NotificationDdbConstants.NAME_STATUS, NotificationDdbConstants.FIELD_STATUS,
        NotificationDdbConstants.NAME_IS_DELETED, NotificationDdbConstants.FIELD_IS_DELETED,
        NotificationDdbConstants.NAME_UPDATED_AT, NotificationDdbConstants.FIELD_UPDATED_AT);
  }

  private Map<String, AttributeValue> nowValues(Instant now) {
    // 1) 현재 시각 기반 DynamoDB AttributeValue를 구성한다.
    return Map.of(
        NotificationDdbConstants.VALUE_NOW,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())),
        NotificationDdbConstants.VALUE_FALSE,
        AttributeValue.fromBool(false),
        NotificationDdbConstants.VALUE_TRUE,
        AttributeValue.fromBool(true));
  }

  private boolean execute(Update update) {
    try {
      // 1) 단일 Update 요청을 TransactWriteItems로 실행한다.
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(TransactWriteItem.builder().update(update).build())
              .build()
      );

      // 2) 조건부 트랜잭션 Update가 성공하면 true를 반환한다.
      return true;

    } catch (ConditionalCheckFailedException | TransactionCanceledException e) {
      // 3) 조건 불일치 또는 트랜잭션 취소는 상태 전이 실패로 보고 false를 반환한다.
      return false;
    }
  }
}
