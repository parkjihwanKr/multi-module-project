package com.memecommerce.notification.infra.repository;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;
import com.memecommerce.notification.infra.constants.NotificationDdbConstants;
import com.memecommerce.notification.infra.mapper.CreateNotificationItemMapper;
import com.memecommerce.notification.infra.validator.NotificationValidator;
import com.memecommerce.notification.port.repository.NotificationAtomicRepositoryV1;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class NotificationAtomicRepositoryImplV1 implements NotificationAtomicRepositoryV1 {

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

  @Override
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

  @Override
  public List<String> deleteBulk(List<String> idList, String sub) {
    // 1) 벌크 삭제 요청 인자 검증
    validateDeleteBulkArguments(idList, sub);

    // 2) 삭제 시각과 사용자 식별자 보정
    Instant now = Instant.now();
    String normalizedSub = sub.trim();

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
}