package com.memecommerce.notification.infra.consumer.event.repository;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.entity.NotificationStatus;
import com.memecommerce.notification.infra.consumer.event.validator.NotificationConsumerEventValidator;
import com.memecommerce.notification.infra.ddb.outbox.NotificationOutbox;
import com.memecommerce.notification.infra.ddb.outbox.NotificationOutboxStatus;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class NotificationConsumerEventDdbAdapterV1 {
  private static final String FIELD_ID = "id";
  private static final String FIELD_STATUS = "status";
  private static final String FIELD_UPDATED_AT = "updatedAt";
  private static final String FIELD_DELIVERED_AT = "deliveredAt";
  private static final String FIELD_READ_AT = "readAt";
  private static final String FIELD_IS_READ = "isRead";
  private static final String FIELD_IS_DELETED = "isDeleted";
  private static final String FIELD_DELETED_AT = "deletedAt";
  private static final String FIELD_LAST_ERROR = "lastError";

  private final DynamoDbClient dynamoDbClient;
  private final String notificationTable;
  private final String outboxTable;
  private final NotificationConsumerEventValidator validator;

  public NotificationConsumerEventDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String notificationTable,
      String outboxTable,
      NotificationConsumerEventValidator validator) {
    this.dynamoDbClient = validator.requireDynamoDbClient(dynamoDbClient);
    this.notificationTable = validator.requireTable("notificationTable", notificationTable);
    this.outboxTable = validator.requireTable("outboxTable", outboxTable);
    this.validator = validator;
  }

  public Optional<Notification> getById(String notificationId) {
    validator.requireId("notificationId", notificationId);
    Map<String, AttributeValue> item = getItem(notificationTable, notificationId.trim());
    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(toNotification(item));
  }

  public Optional<NotificationOutbox> getOutboxById(String outboxId) {
    validator.requireId("outboxId", outboxId);
    Map<String, AttributeValue> item = getItem(outboxTable, outboxId.trim());
    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(toOutbox(item));
  }

  public boolean createNotificationIfAbsent(Notification notification) {
    validator.requireNotification(notification);
    try {
      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(notificationTable)
              .item(toNotificationItem(notification))
              .conditionExpression("attribute_not_exists(id)")
              .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public boolean tryMarkOutboxProcessing(String outboxId, Instant now) {
    return updateOutboxStatus(
        outboxId,
        NotificationOutboxStatus.PENDING,
        NotificationOutboxStatus.PROCESSING,
        null,
        now);
  }

  public boolean markOutboxDone(String outboxId, Instant now) {
    return updateOutboxStatus(
        outboxId,
        NotificationOutboxStatus.PROCESSING,
        NotificationOutboxStatus.DONE,
        null,
        now);
  }

  public boolean markOutboxFailed(String outboxId, String lastError, Instant now) {
    return updateOutboxStatus(
        outboxId,
        NotificationOutboxStatus.PROCESSING,
        NotificationOutboxStatus.FAILED,
        truncate(lastError),
        now);
  }

  public boolean tryMarkProcessing(String notificationId, Instant now) {
    return updateNotificationStatus(
        notificationId, NotificationStatus.PENDING, NotificationStatus.PROCESSING, false, now);
  }

  public boolean markDeliveredIfProcessing(String notificationId, Instant now) {
    return updateNotificationStatus(
        notificationId, NotificationStatus.PROCESSING, NotificationStatus.DELIVERED, true, now);
  }

  public boolean markFailedIfProcessing(String notificationId, Instant now) {
    return updateNotificationStatus(
        notificationId, NotificationStatus.PROCESSING, NotificationStatus.FAILED, false, now);
  }

  public boolean markReadIfUnread(String notificationId, Instant now) {
    validator.requireId("notificationId", notificationId);
    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(notificationTable)
              .key(key(notificationId.trim()))
              .updateExpression("SET #isRead = :true, #readAt = :now, #updatedAt = :now")
              .conditionExpression(
                  "attribute_exists(#id) AND (attribute_not_exists(#isRead) OR #isRead = :false) "
                      + "AND attribute_not_exists(#readAt)")
              .expressionAttributeNames(
                  Map.of(
                      "#id", FIELD_ID,
                      "#isRead", FIELD_IS_READ,
                      "#readAt", FIELD_READ_AT,
                      "#updatedAt", FIELD_UPDATED_AT))
              .expressionAttributeValues(readNowValues(now))
              .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public boolean markCancelledIfDeleted(String notificationId, Instant now) {
    validator.requireId("notificationId", notificationId);
    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(notificationTable)
              .key(key(notificationId.trim()))
              .updateExpression("SET #status = :target, #updatedAt = :now")
              .conditionExpression(
                  "attribute_exists(#id) AND #isDeleted = :true "
                      + "AND (#status = :pending OR #status = :processing)")
              .expressionAttributeNames(
                  Map.of(
                      "#id", FIELD_ID,
                      "#status", FIELD_STATUS,
                      "#isDeleted", FIELD_IS_DELETED,
                      "#updatedAt", FIELD_UPDATED_AT))
              .expressionAttributeValues(
                  Map.of(
                      ":true", AttributeValue.fromBool(true),
                      ":pending", AttributeValue.fromS(NotificationStatus.PENDING.getValue()),
                      ":processing", AttributeValue.fromS(NotificationStatus.PROCESSING.getValue()),
                      ":target", AttributeValue.fromS(NotificationStatus.CANCELLED.getValue()),
                      ":now", time(now)))
              .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  private Map<String, AttributeValue> getItem(String table, String id) {
    return dynamoDbClient.getItem(
        GetItemRequest.builder()
            .tableName(table)
            .key(key(id))
            .build())
        .item();
  }

  private boolean updateNotificationStatus(
      String notificationId,
      NotificationStatus expected,
      NotificationStatus target,
      boolean delivered,
      Instant now) {
    validator.requireId("notificationId", notificationId);
    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(notificationTable)
              .key(key(notificationId.trim()))
              .updateExpression(delivered
                  ? "SET #status = :target, #updatedAt = :now, #deliveredAt = :now"
                  : "SET #status = :target, #updatedAt = :now")
              .conditionExpression("attribute_exists(#id) AND #status = :expected")
              .expressionAttributeNames(statusAttributeNames(delivered))
              .expressionAttributeValues(
                  Map.of(
                      ":expected", AttributeValue.fromS(expected.getValue()),
                      ":target", AttributeValue.fromS(target.getValue()),
                      ":now", time(now)))
              .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  private boolean updateOutboxStatus(
      String outboxId,
      NotificationOutboxStatus expected,
      NotificationOutboxStatus target,
      String lastError,
      Instant now) {
    validator.requireId("outboxId", outboxId);
    try {
      Map<String, String> names = new HashMap<>();
      names.put("#id", FIELD_ID);
      names.put("#status", FIELD_STATUS);
      names.put("#updatedAt", FIELD_UPDATED_AT);

      Map<String, AttributeValue> values = new HashMap<>();
      values.put(":expected", AttributeValue.fromS(expected.getCode()));
      values.put(":target", AttributeValue.fromS(target.getCode()));
      values.put(":now", time(now));

      String updateExpression = "SET #status = :target, #updatedAt = :now";
      if (lastError != null) {
        names.put("#lastError", FIELD_LAST_ERROR);
        values.put(":lastError", AttributeValue.fromS(lastError));
        updateExpression += ", #lastError = :lastError";
      }

      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(outboxTable)
              .key(key(outboxId.trim()))
              .updateExpression(updateExpression)
              .conditionExpression("attribute_exists(#id) AND #status = :expected")
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  private NotificationOutbox toOutbox(Map<String, AttributeValue> item) {
    return NotificationOutbox.of(
        readS(item, "id"),
        readS(item, "type"),
        readS(item, "status"),
        readS(item, "sourceEventId"),
        readS(item, "sourceDomain"),
        readS(item, "sourceAggregateType"),
        readS(item, "sourceAggregateId"),
        readS(item, "eventType"),
        readS(item, "category"),
        NotificationAudienceType.from(readS(item, "audienceType")),
        NotificationAudienceType.from(readS(item, "senderAudienceType")),
        NotificationChannel.from(readS(item, "channel")),
        NotificationSeverity.from(readS(item, "severity")),
        readS(item, "targetKey"),
        readS(item, "senderKey"),
        readS(item, "channelTarget"),
        readS(item, "templateCode"),
        readS(item, "title"),
        readS(item, "message"),
        readS(item, "dedupeKey"),
        readS(item, "metadataJson"),
        readS(item, "payloadJson"),
        readS(item, "idempotencyKey"),
        readInt(item, "retryCount"),
        readInt(item, "maxRetryCount"),
        readS(item, "lastError"),
        readInstant(item, "occurredAt"),
        readInstant(item, "scheduledAt"),
        readInstant(item, "createdAt"),
        readInstant(item, "updatedAt"));
  }

  private Notification toNotification(Map<String, AttributeValue> item) {
    return Notification.builder()
        .id(readS(item, "id"))
        .sourceEventId(readS(item, "sourceEventId"))
        .sourceDomain(readS(item, "sourceDomain"))
        .sourceAggregateType(readS(item, "sourceAggregateType"))
        .sourceAggregateId(readS(item, "sourceAggregateId"))
        .eventType(readS(item, "eventType"))
        .category(readS(item, "category"))
        .status(NotificationStatus.from(readS(item, "status")))
        .severity(NotificationSeverity.from(readS(item, "severity")))
        .audienceType(NotificationAudienceType.from(readS(item, "audienceType")))
        .senderAudienceType(NotificationAudienceType.from(readS(item, "senderAudienceType")))
        .channel(NotificationChannel.from(readS(item, "channel")))
        .targetKey(readS(item, "targetKey"))
        .senderKey(readS(item, "senderKey"))
        .channelTarget(readS(item, "channelTarget"))
        .broadcastId(readS(item, "broadcastId"))
        .templateCode(readS(item, "templateCode"))
        .title(readS(item, "title"))
        .message(readS(item, "message"))
        .dedupeKey(readS(item, "dedupeKey"))
        .metadataJson(readS(item, "metadataJson"))
        .payloadJson(readS(item, "payloadJson"))
        .occurredAt(readInstant(item, "occurredAt"))
        .scheduledAt(readInstant(item, "scheduledAt"))
        .deliveredAt(readInstant(item, "deliveredAt"))
        .readAt(readInstant(item, "readAt"))
        .isRead(readBool(item, FIELD_IS_READ) || readInstant(item, FIELD_READ_AT) != null)
        .expiresAt(readInstant(item, "expiresAt"))
        .createdAt(readInstant(item, "createdAt"))
        .updatedAt(readInstant(item, "updatedAt"))
        .isDeleted(readBool(item, "isDeleted"))
        .deletedAt(readInstant(item, "deletedAt"))
        .ver(readLong(item, "ver"))
        .sub(readS(item, "sub"))
        .build();
  }

  private Map<String, AttributeValue> toNotificationItem(Notification notification) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, "id", notification.getId());
    putString(item, "sourceEventId", notification.getSourceEventId());
    putString(item, "sourceDomain", notification.getSourceDomain());
    putString(item, "sourceAggregateType", notification.getSourceAggregateType());
    putString(item, "sourceAggregateId", notification.getSourceAggregateId());
    putString(item, "eventType", notification.getEventType());
    putString(item, "category", notification.getCategory());
    putString(
        item,
        "status",
        notification.getStatus() == null ? null : notification.getStatus().getValue());
    putString(
        item,
        "severity",
        notification.getSeverity() == null ? null : notification.getSeverity().getValue());
    putString(
        item,
        "audienceType",
        notification.getAudienceType() == null ? null : notification.getAudienceType().getValue());
    putString(
        item,
        "senderAudienceType",
        notification.getSenderAudienceType() == null
            ? null
            : notification.getSenderAudienceType().getValue());
    putString(
        item,
        "channel",
        notification.getChannel() == null ? null : notification.getChannel().getValue());
    putString(item, "targetKey", notification.getTargetKey());
    putString(item, "senderKey", notification.getSenderKey());
    putString(item, "channelTarget", notification.getChannelTarget());
    putString(item, "broadcastId", notification.getBroadcastId());
    putString(item, "templateCode", notification.getTemplateCode());
    putString(item, "title", notification.getTitle());
    putString(item, "message", notification.getMessage());
    putString(item, "dedupeKey", notification.getDedupeKey());
    putString(item, "metadataJson", notification.getMetadataJson());
    putString(item, "payloadJson", notification.getPayloadJson());
    putInstant(item, "occurredAt", notification.getOccurredAt());
    putInstant(item, "scheduledAt", notification.getScheduledAt());
    putInstant(item, "deliveredAt", notification.getDeliveredAt());
    putInstant(item, "readAt", notification.getReadAt());
    item.put(FIELD_IS_READ, AttributeValue.fromBool(notification.isRead()));
    putInstant(item, "expiresAt", notification.getExpiresAt());
    putInstant(item, "createdAt", notification.getCreatedAt());
    putInstant(item, "updatedAt", notification.getUpdatedAt());
    item.put("isDeleted", AttributeValue.fromBool(notification.isDeleted()));
    putInstant(item, "deletedAt", notification.getDeletedAt());
    if (notification.getVer() != null) {
      item.put("ver", AttributeValue.fromN(Long.toString(notification.getVer())));
    }
    putString(item, "sub", notification.getSub());
    return item;
  }

  private Map<String, String> statusAttributeNames(boolean delivered) {
    Map<String, String> names = new HashMap<>();
    names.put("#id", FIELD_ID);
    names.put("#status", FIELD_STATUS);
    names.put("#updatedAt", FIELD_UPDATED_AT);
    if (delivered) {
      names.put("#deliveredAt", FIELD_DELIVERED_AT);
    }
    return names;
  }

  private Map<String, AttributeValue> key(String id) {
    return Map.of(FIELD_ID, AttributeValue.fromS(id));
  }

  private Map<String, AttributeValue> nowValues(Instant now) {
    return Map.of(":now", time(now));
  }

  private Map<String, AttributeValue> readNowValues(Instant now) {
    return Map.of(
        ":now", time(now),
        ":false", AttributeValue.fromBool(false),
        ":true", AttributeValue.fromBool(true));
  }

  private AttributeValue time(Instant now) {
    Instant effectiveNow = now == null ? Instant.now() : now;
    return AttributeValue.fromN(Long.toString(effectiveNow.toEpochMilli()));
  }

  private String readS(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value == null ? null : value.s();
  }

  private int readInt(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return 0;
    }
    return Integer.parseInt(value.n());
  }

  private Long readLong(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.parseLong(value.n());
  }

  private boolean readBool(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value != null && Boolean.TRUE.equals(value.bool());
  }

  private Instant readInstant(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Instant.ofEpochMilli(Long.parseLong(value.n()));
  }

  private String truncate(String value) {
    if (value == null || value.isBlank()) {
      return "Unknown notification consume failure";
    }
    return value.length() <= 500 ? value : value.substring(0, 500);
  }

  private void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value != null && !value.isBlank()) {
      item.put(key, AttributeValue.fromS(value));
    }
  }

  private void putInstant(Map<String, AttributeValue> item, String key, Instant value) {
    if (value != null) {
      item.put(key, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
    }
  }
}
