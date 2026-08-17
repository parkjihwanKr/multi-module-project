package com.memecommerce.notification.infra.repository;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;
import com.memecommerce.notification.infra.constants.NotificationDdbConstants;
import com.memecommerce.notification.infra.mapper.CreateNotificationItemMapper;
import com.memecommerce.notification.infra.validator.NotificationValidator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class NotificationAtomicRepositoryImplV1{

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final NotificationValidator validator;

  public NotificationAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, NotificationValidator validator) {
    this.dynamoDbClient =
        NotificationRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = NotificationRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public void create(Notification notification) {
    // 1) 생성할 Notification 필수값 검증
    validator.validateCreate(notification);

    // 2) 동일 id가 없을 때만 Notification 신규 저장
    dynamoDbClient.putItem(
        PutItemRequest.builder()
            .tableName(table)
            .conditionExpression(NotificationDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .expressionAttributeNames(
                Map.of(
                    NotificationDdbConstants.NAME_ID,
                    NotificationDdbConstants.FIELD_ID))
            .item(CreateNotificationItemMapper.toItem(notification))
            .build());
  }

  public List<String> deleteBulk(List<String> idList, String sub) {
    // 1) 벌크 삭제 요청 인자 검증
    validateDeleteBulkArguments(idList, sub);

    // 2) 삭제 시각과 사용자 식별자 보정
    Instant now = Instant.now();
    String normalizedSub = sub.trim();

    List<String> batchDeletedIds = deleteBulkInBatches(idList, normalizedSub, now);
    if (!batchDeletedIds.isEmpty()) {
      return batchDeletedIds;
    }

    // 3) 실제 삭제 처리된 Notification id 수집
    List<String> deletedIds = new ArrayList<>();

    // 4) 요청된 Notification id를 순회하며 소프트 삭제 처리
    for (String id : idList) {
      // 5) Notification id 보정
      String normalizedId = normalizeId(id);
      if (normalizedId == null) continue;

      try {
        // 6) 소유자와 삭제 상태 조건을 만족하는 경우에만 소프트 삭제
        dynamoDbClient.updateItem(buildSoftDeleteRequest(normalizedId, normalizedSub, now));

        // 7) 삭제 성공한 Notification id 기록
        deletedIds.add(normalizedId);
      } catch (ConditionalCheckFailedException e) {
        // 8) 이미 삭제됐거나 소유자가 다른 알림은 무시
      }
    }

    // 9) 삭제 성공한 Notification id 목록 반환
    return deletedIds;
  }

  public void markReadList(List<String> idList){
    if (idList == null || idList.isEmpty()) {
      return;
    }

    Instant now = Instant.now();
    Set<String> notificationIdSet = new LinkedHashSet<>();
    for (String id : idList) {
      String notificationId = normalizeId(id);
      if (notificationId == null) {
        throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "idList");
      }
      notificationIdSet.add(notificationId);
    }

    List<String> notificationIdList = List.copyOf(notificationIdSet);
    for (int fromIndex = 0; fromIndex < notificationIdList.size(); fromIndex += 100) {
      List<String> idBatch = notificationIdList.subList(
          fromIndex,
          Math.min(fromIndex + 100, notificationIdList.size()));
      try {
        List<TransactWriteItem> transactItems = idBatch.stream()
            .map(notificationId -> TransactWriteItem.builder()
                .update(buildMarkReadUpdate(notificationId, now))
                .build())
            .toList();
        dynamoDbClient.transactWriteItems(
            TransactWriteItemsRequest.builder().transactItems(transactItems).build());
      } catch (TransactionCanceledException exception) {
        // 동시 요청으로 일부 항목이 이미 읽힘 처리된 경우에만 개별 멱등 재시도한다.
        for (String notificationId : idBatch) {
          try {
            dynamoDbClient.updateItem(buildMarkReadRequest(notificationId, now));
          } catch (ConditionalCheckFailedException ignored) {
            // 이미 읽었거나 삭제된 알림은 읽음 처리 완료 상태로 간주한다.
          }
        }
      }
    }
  }

  private void validateDeleteBulkArguments(List<String> idList, String sub) {
    // 1) 삭제 대상 Notification id 목록 검증
    if (idList == null || idList.isEmpty()) {
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "idList");
    }

    // 2) 삭제 요청 사용자 sub 검증
    if (sub == null || sub.isBlank()) {
      throw new NotificationCustomException(NotificationExceptionCode.REQUIRED_FIELDS, "sub");
    }
  }

  private String normalizeId(String id) {
    // 1) 빈 Notification id는 삭제 대상에서 제외
    if (id == null || id.isBlank()) return null;

    // 2) Notification id 앞뒤 공백 제거
    return id.trim();
  }

  private UpdateItemRequest buildSoftDeleteRequest(String notificationId, String sub, Instant now) {
    // 1) Notification 소프트 삭제 UpdateItem 요청 생성
    return UpdateItemRequest.builder()
        .tableName(table)
        .key(notificationKey(notificationId))
        .updateExpression(NotificationDdbConstants.SET_SOFT_DELETE_NOW)
        .conditionExpression(NotificationDdbConstants.CONDITION_SOFT_DELETE_BY_SUB)
        .expressionAttributeNames(softDeleteAttributeNames())
        .expressionAttributeValues(softDeleteAttributeValues(sub, now))
        .build();
  }

  private List<String> deleteBulkInBatches(List<String> idList, String sub, Instant now) {
    Set<String> notificationIdSet = new LinkedHashSet<>();
    for (String id : idList) {
      String normalizedId = normalizeId(id);
      if (normalizedId != null) {
        notificationIdSet.add(normalizedId);
      }
    }

    List<String> deletedIds = new ArrayList<>();
    List<String> notificationIdList = List.copyOf(notificationIdSet);
    for (int fromIndex = 0; fromIndex < notificationIdList.size(); fromIndex += 100) {
      List<String> idBatch = notificationIdList.subList(
          fromIndex,
          Math.min(fromIndex + 100, notificationIdList.size()));
      try {
        List<TransactWriteItem> transactItems = idBatch.stream()
            .map(notificationId -> TransactWriteItem.builder()
                .update(buildSoftDeleteUpdate(notificationId, sub, now))
                .build())
            .toList();
        dynamoDbClient.transactWriteItems(
            TransactWriteItemsRequest.builder().transactItems(transactItems).build());
        deletedIds.addAll(idBatch);
      } catch (TransactionCanceledException exception) {
        for (String notificationId : idBatch) {
          try {
            dynamoDbClient.updateItem(buildSoftDeleteRequest(notificationId, sub, now));
            deletedIds.add(notificationId);
          } catch (ConditionalCheckFailedException ignored) {
            // 이미 삭제됐거나 소유자가 아닌 항목은 삭제 대상에서 제외한다.
          }
        }
      }
    }
    return deletedIds;
  }

  private Update buildSoftDeleteUpdate(String notificationId, String sub, Instant now) {
    return Update.builder()
        .tableName(table)
        .key(notificationKey(notificationId))
        .updateExpression(NotificationDdbConstants.SET_SOFT_DELETE_NOW)
        .conditionExpression(NotificationDdbConstants.CONDITION_SOFT_DELETE_BY_SUB)
        .expressionAttributeNames(softDeleteAttributeNames())
        .expressionAttributeValues(softDeleteAttributeValues(sub, now))
        .build();
  }

  private UpdateItemRequest buildMarkReadRequest(String notificationId, Instant now) {
    return UpdateItemRequest.builder()
        .tableName(table)
        .key(notificationKey(notificationId))
        .updateExpression(NotificationDdbConstants.SET_READ_AT_UPDATED_AT_NOW)
        .conditionExpression(NotificationDdbConstants.CONDITION_MARK_READ_IF_UNREAD
            + " AND " + NotificationDdbConstants.CONDITION_NOT_DELETED)
        .expressionAttributeNames(readAttributeNames())
        .expressionAttributeValues(readAttributeValues(now))
        .build();
  }

  private Update buildMarkReadUpdate(String notificationId, Instant now) {
    return Update.builder()
        .tableName(table)
        .key(notificationKey(notificationId))
        .updateExpression(NotificationDdbConstants.SET_READ_AT_UPDATED_AT_NOW)
        .conditionExpression(NotificationDdbConstants.CONDITION_MARK_READ_IF_UNREAD
            + " AND " + NotificationDdbConstants.CONDITION_NOT_DELETED)
        .expressionAttributeNames(readAttributeNames())
        .expressionAttributeValues(readAttributeValues(now))
        .build();
  }

  private Map<String, AttributeValue> notificationKey(String notificationId) {
    // 1) Notification 단건 식별 키 생성
    return Map.of(
        NotificationDdbConstants.FIELD_ID,
        AttributeValue.fromS(notificationId));
  }

  private Map<String, String> softDeleteAttributeNames() {
    // 1) 소프트 삭제 expression attribute name 매핑
    return Map.of(
        NotificationDdbConstants.NAME_ID, NotificationDdbConstants.FIELD_ID,
        NotificationDdbConstants.NAME_SUB, NotificationDdbConstants.FIELD_SUB,
        NotificationDdbConstants.NAME_IS_DELETED, NotificationDdbConstants.FIELD_IS_DELETED,
        NotificationDdbConstants.NAME_DELETED_AT, NotificationDdbConstants.FIELD_DELETED_AT,
        NotificationDdbConstants.NAME_UPDATED_AT, NotificationDdbConstants.FIELD_UPDATED_AT);
  }

  private Map<String, String> readAttributeNames() {
    return Map.of(
        NotificationDdbConstants.NAME_ID, NotificationDdbConstants.FIELD_ID,
        NotificationDdbConstants.NAME_IS_READ, NotificationDdbConstants.FIELD_IS_READ,
        NotificationDdbConstants.NAME_READ_AT, NotificationDdbConstants.FIELD_READ_AT,
        NotificationDdbConstants.NAME_IS_DELETED, NotificationDdbConstants.FIELD_IS_DELETED,
        NotificationDdbConstants.NAME_UPDATED_AT, NotificationDdbConstants.FIELD_UPDATED_AT);
  }

  private Map<String, AttributeValue> softDeleteAttributeValues(String sub, Instant now) {
    // 1) 삭제/수정 시각을 epoch millis 문자열로 변환
    String epochMillis = Long.toString(now.toEpochMilli());

    // 2) 소프트 삭제 expression attribute value 매핑
    return Map.of(
        NotificationDdbConstants.VALUE_SUB, AttributeValue.fromS(sub),
        NotificationDdbConstants.VALUE_TRUE, AttributeValue.fromBool(true),
        NotificationDdbConstants.VALUE_FALSE, AttributeValue.fromBool(false),
        NotificationDdbConstants.VALUE_DELETED_AT, AttributeValue.fromN(epochMillis),
        NotificationDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromN(epochMillis));
  }

  private Map<String, AttributeValue> readAttributeValues(Instant now) {
    AttributeValue nowValue = AttributeValue.fromN(Long.toString(now.toEpochMilli()));
    return Map.of(
        NotificationDdbConstants.VALUE_NOW, nowValue,
        NotificationDdbConstants.VALUE_FALSE, AttributeValue.fromBool(false),
        NotificationDdbConstants.VALUE_TRUE, AttributeValue.fromBool(true));
  }
}
