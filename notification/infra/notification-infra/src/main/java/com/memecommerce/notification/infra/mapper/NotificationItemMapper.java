package com.memecommerce.notification.infra.mapper;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.entity.NotificationStatus;
import com.memecommerce.notification.infra.constants.NotificationDdbConstants;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class NotificationItemMapper {
  public static Notification toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) return null;

    return Notification.builder()
        .id(readS(item, NotificationDdbConstants.FIELD_ID))
        .sourceEventId(readS(item, NotificationDdbConstants.FIELD_SOURCE_EVENT_ID))
        .sourceDomain(readS(item, NotificationDdbConstants.FIELD_SOURCE_DOMAIN))
        .sourceAggregateType(readS(item, NotificationDdbConstants.FIELD_SOURCE_AGGREGATE_TYPE))
        .sourceAggregateId(readS(item, NotificationDdbConstants.FIELD_SOURCE_AGGREGATE_ID))
        .eventType(readS(item, NotificationDdbConstants.FIELD_EVENT_TYPE))
        .category(readS(item, NotificationDdbConstants.FIELD_CATEGORY))
        .status(NotificationStatus.from(readS(item, NotificationDdbConstants.FIELD_STATUS)))
        .severity(
            NotificationSeverity.from(readS(item, NotificationDdbConstants.FIELD_SEVERITY)))
        .audienceType(
            NotificationAudienceType.from(
                readS(item, NotificationDdbConstants.FIELD_AUDIENCE_TYPE)))
        .senderAudienceType(
            NotificationAudienceType.from(
                readS(item, NotificationDdbConstants.FIELD_SENDER_AUDIENCE_TYPE)))
        .channel(
            NotificationChannel.from(readS(item, NotificationDdbConstants.FIELD_CHANNEL)))
        .targetKey(readS(item, NotificationDdbConstants.FIELD_TARGET_KEY))
        .senderKey(readS(item, NotificationDdbConstants.FIELD_SENDER_KEY))
        .channelTarget(readS(item, NotificationDdbConstants.FIELD_CHANNEL_TARGET))
        .broadcastId(readS(item, NotificationDdbConstants.FIELD_BROADCAST_ID))
        .templateCode(readS(item, NotificationDdbConstants.FIELD_TEMPLATE_CODE))
        .title(readS(item, NotificationDdbConstants.FIELD_TITLE))
        .message(readS(item, NotificationDdbConstants.FIELD_MESSAGE))
        .dedupeKey(readS(item, NotificationDdbConstants.FIELD_DEDUPE_KEY))
        .metadataJson(readS(item, NotificationDdbConstants.FIELD_METADATA_JSON))
        .payloadJson(readS(item, NotificationDdbConstants.FIELD_PAYLOAD_JSON))
        .occurredAt(readInstant(item, NotificationDdbConstants.FIELD_OCCURRED_AT))
        .scheduledAt(readInstant(item, NotificationDdbConstants.FIELD_SCHEDULED_AT))
        .deliveredAt(readInstant(item, NotificationDdbConstants.FIELD_DELIVERED_AT))
        .readAt(readInstant(item, NotificationDdbConstants.FIELD_READ_AT))
        .isRead(readBool(item, NotificationDdbConstants.FIELD_IS_READ)
            || readInstant(item, NotificationDdbConstants.FIELD_READ_AT) != null)
        .expiresAt(readInstant(item, NotificationDdbConstants.FIELD_EXPIRES_AT))
        .createdAt(readInstant(item, NotificationDdbConstants.FIELD_CREATED_AT))
        .updatedAt(readInstant(item, NotificationDdbConstants.FIELD_UPDATED_AT))
        .isDeleted(readBool(item, NotificationDdbConstants.FIELD_IS_DELETED))
        .deletedAt(readInstant(item, NotificationDdbConstants.FIELD_DELETED_AT))
        .ver(readLong(item, NotificationDdbConstants.FIELD_VER))
        .sub(readS(item, NotificationDdbConstants.FIELD_SUB))
        .build();
  }

  private static String readS(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null) return null;
    return value.s();
  }

  private static Instant readInstant(Map<String, AttributeValue> item, String key) {
    Long epochMillis = readLong(item, key);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }

  private static Long readLong(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    if (value == null || value.n() == null || value.n().isBlank()) return null;
    return Long.parseLong(value.n());
  }

  private static boolean readBool(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item.get(key);
    return value != null && Boolean.TRUE.equals(value.bool());
  }

  public static void putString(Map<String, AttributeValue> item, String key, String value) {
    if (value != null && !value.isBlank()) {
      item.put(key, AttributeValue.fromS(value));
    }
  }

  public static void putInstant(Map<String, AttributeValue> item, String key, Instant value) {
    if (value != null) {
      item.put(key, AttributeValue.fromN(Long.toString(value.toEpochMilli())));
    }
  }
}
