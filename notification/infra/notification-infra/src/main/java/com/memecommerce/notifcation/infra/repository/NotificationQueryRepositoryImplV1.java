package com.memecommerce.notifcation.infra.repository;

import com.memecommerce.common.infra.CursorCodec;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.port.repository.NotificationQueryRepositoryV1;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class NotificationQueryRepositoryImplV1 implements NotificationQueryRepositoryV1 {
  private final DynamoDbTable<Notification> notificationTable;

  public NotificationQueryRepositoryImplV1(
      DynamoDbEnhancedClient enhancedClient,
      String tableName
  ) {
    this.notificationTable = enhancedClient.table(
        requireNonBlank("tableName", tableName),
        TableSchema.fromImmutableClass(Notification.class)
    );
  }

  @Override
  public Optional<Notification> getById(String id) {
    if (id == null || id.isBlank()) return Optional.empty();

    return Optional.ofNullable(
        notificationTable.getItem(Key.builder().partitionValue(id.trim()).build())
    );
  }

  @Override
  public PageResult<Notification> getMyPage(String sub, PageRequest pageRequest) {
    if (sub == null || sub.isBlank()) return PageResult.empty();

    PageRequest safeRequest = pageRequest == null
        ? PageRequest.of(PageRequestDefaults.DEFAULT_SIZE, null)
        : pageRequest;
    int size = safeRequest.clampSize(
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE
    );

    QueryEnhancedRequest.Builder requestBuilder = QueryEnhancedRequest.builder()
        .queryConditional(QueryConditional.keyEqualTo(Key.builder().partitionValue(sub.trim()).build()))
        .scanIndexForward(false)
        .limit(size);

    Map<String, AttributeValue> startKey = CursorCodec.decode(safeRequest.getCursor());
    if (!startKey.isEmpty()) {
      requestBuilder.exclusiveStartKey(startKey);
    }

    DynamoDbIndex<Notification> index =
        notificationTable.index(Notification.TARGET_KEY_CREATED_AT_INDEX);

    java.util.Iterator<Page<Notification>> iterator = index.query(requestBuilder.build()).iterator();
    if (!iterator.hasNext()) {
      return PageResult.empty();
    }

    Page<Notification> page = iterator.next();
    List<Notification> items = new ArrayList<>();
    for (Notification item : page.items()) {
      if (item == null || item.getIsDeleted()) continue;
      items.add(item);
    }

    String nextCursor = CursorCodec.encode(page.lastEvaluatedKey());
    return PageResult.of(items, nextCursor, nextCursor != null);
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " is required");
    }
    return value.trim();
  }
}
