package com.memecommerce.notification.infra.repository;

import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.port.repository.NotificationQueryRepositoryV1;
import com.memecommerce.notification.infra.constants.NotificationDdbConstants;
import com.memecommerce.notification.infra.mapper.NotificationItemMapper;
import com.memecommerce.notification.infra.validator.NotificationValidator;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class NotificationQueryRepositoryImplV1 implements NotificationQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final NotificationValidator validator;

  public NotificationQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, NotificationValidator validator) {
    this.dynamoDbClient =
        NotificationRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = NotificationRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  @Override
  public Optional<Notification> getById(String id) {
    // 1) 조회 대상 Notification id 검증
    validator.requireId(id);

    // 2) Notification 단건 조회 요청
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(NotificationRepositorySupport.pk(id.trim()))
                    .build())
            .item();

    // 3) 조회 결과가 없으면 Optional.empty 반환
    if (item == null || item.isEmpty()) return Optional.empty();

    // 4) DynamoDB item을 Notification 도메인으로 변환
    return Optional.of(NotificationItemMapper.toDomain(item));
  }

  @Override
  public PageResult<Notification> getMyPage(String sub, PageRequest pageRequest) {
    // 1) 조회 대상 사용자 sub 검증
    if (sub == null || sub.isBlank()) return PageResult.empty();

    // 2) PageRequest가 없으면 기본 페이지 요청으로 보정
    PageRequest safeRequest =
        pageRequest == null
            ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
            : pageRequest;

    // 3) 페이지 크기를 허용 범위 안으로 보정
    int size =
        safeRequest.clampSize(
            PageRequestDefaults.MIN_SIZE,
            PageRequestDefaults.MAX_SIZE);

    // 4) 사용자별 Notification 페이지 조회 요청 구성
    QueryRequest.Builder requestBuilder =
        QueryRequest.builder()
            .tableName(table)
            .indexName(NotificationDdbConstants.TARGET_KEY_CREATED_AT_INDEX)
            .keyConditionExpression(
                NotificationDdbConstants.NAME_TARGET_KEY
                    + " = "
                    + NotificationDdbConstants.VALUE_TARGET)
            .expressionAttributeNames(
                Map.of(
                    NotificationDdbConstants.NAME_TARGET_KEY,
                    NotificationDdbConstants.FIELD_TARGET_KEY))
            .expressionAttributeValues(
                Map.of(NotificationDdbConstants.VALUE_TARGET, AttributeValue.fromS(sub.trim())))
            .scanIndexForward(false)
            .limit(size);

    // 5) 커서가 있으면 다음 페이지 시작 키로 설정
    Map<String, AttributeValue> startKey = CursorCodec.decode(safeRequest.getCursor());
    if (!startKey.isEmpty()) {
      requestBuilder.exclusiveStartKey(startKey);
    }

    // 6) Notification 목록 조회 실행
    QueryResponse response = dynamoDbClient.query(requestBuilder.build());

    // 7) 조회 item을 도메인으로 변환하고 삭제된 알림은 제외
    List<Notification> items = new ArrayList<>();
    for (Map<String, AttributeValue> item : response.items()) {
      Notification notification = NotificationItemMapper.toDomain(item);
      if (notification == null || notification.isDeleted()) continue;
      items.add(notification);
    }

    // 8) 다음 페이지 커서를 생성하고 PageResult로 반환
    String nextCursor = CursorCodec.encode(response.lastEvaluatedKey());
    return PageResult.of(items, nextCursor, nextCursor != null);
  }

  @Override
  public List<Notification> findByIdList(List<String> idList) {
    if (idList == null || idList.isEmpty()) {
      return List.of();
    }

    Set<String> normalizedIdSet = new LinkedHashSet<>();
    for (String id : idList) {
      validator.requireId(id);
      normalizedIdSet.add(id.trim());
    }

    List<Map<String, AttributeValue>> keys = normalizedIdSet.stream()
        .map(NotificationRepositorySupport::pk)
        .toList();
    List<Notification> notifications = new ArrayList<>();

    for (int fromIndex = 0; fromIndex < keys.size(); fromIndex += 100) {
      List<Map<String, AttributeValue>> keyBatch =
          keys.subList(fromIndex, Math.min(fromIndex + 100, keys.size()));
      Map<String, KeysAndAttributes> requestItems = Map.of(
          table,
          KeysAndAttributes.builder().keys(keyBatch).consistentRead(true).build());

      while (!requestItems.isEmpty()) {
        BatchGetItemResponse response = dynamoDbClient.batchGetItem(
            BatchGetItemRequest.builder().requestItems(requestItems).build());
        for (Map<String, AttributeValue> item : response.responses().getOrDefault(table, List.of())) {
          Notification notification = NotificationItemMapper.toDomain(item);
          if (notification != null) {
            notifications.add(notification);
          }
        }
        requestItems = response.unprocessedKeys();
      }
    }

    return notifications;
  }
}
