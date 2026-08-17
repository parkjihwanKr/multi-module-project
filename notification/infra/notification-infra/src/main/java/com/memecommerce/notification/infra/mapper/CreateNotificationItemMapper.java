package com.memecommerce.notification.infra.mapper;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.infra.constants.NotificationDdbConstants;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class CreateNotificationItemMapper extends NotificationItemMapper {

  public static Map<String, AttributeValue> toItem(Notification notification) {
    Map<String, AttributeValue> item = new HashMap<>();

    putString(item, NotificationDdbConstants.FIELD_ID, notification.getId());
    putString(item, NotificationDdbConstants.FIELD_SOURCE_EVENT_ID, notification.getSourceEventId());
    putString(item, NotificationDdbConstants.FIELD_SOURCE_DOMAIN, notification.getSourceDomain());
    putString(
        item,
        NotificationDdbConstants.FIELD_SOURCE_AGGREGATE_TYPE,
        notification.getSourceAggregateType());
    putString(
        item,
        NotificationDdbConstants.FIELD_SOURCE_AGGREGATE_ID,
        notification.getSourceAggregateId());
    putString(item, NotificationDdbConstants.FIELD_EVENT_TYPE, notification.getEventType());
    putString(item, NotificationDdbConstants.FIELD_CATEGORY, notification.getCategory());
    putString(
        item,
        NotificationDdbConstants.FIELD_STATUS,
        notification.getStatus() == null ? null : notification.getStatus().getValue());
    putString(
        item,
        NotificationDdbConstants.FIELD_SEVERITY,
        notification.getSeverity() == null ? null : notification.getSeverity().getValue());
    putString(
        item,
        NotificationDdbConstants.FIELD_AUDIENCE_TYPE,
        notification.getAudienceType() == null ? null : notification.getAudienceType().getValue());
    putString(
        item,
        NotificationDdbConstants.FIELD_SENDER_AUDIENCE_TYPE,
        notification.getSenderAudienceType() == null
            ? null
            : notification.getSenderAudienceType().getValue());
    putString(
        item,
        NotificationDdbConstants.FIELD_CHANNEL,
        notification.getChannel() == null ? null : notification.getChannel().getValue());
    putString(item, NotificationDdbConstants.FIELD_TARGET_KEY, notification.getTargetKey());
    putString(item, NotificationDdbConstants.FIELD_SENDER_KEY, notification.getSenderKey());
    putString(item, NotificationDdbConstants.FIELD_CHANNEL_TARGET, notification.getChannelTarget());
    putString(item, NotificationDdbConstants.FIELD_BROADCAST_ID, notification.getBroadcastId());
    putString(item, NotificationDdbConstants.FIELD_TEMPLATE_CODE, notification.getTemplateCode());
    putString(item, NotificationDdbConstants.FIELD_TITLE, notification.getTitle());
    putString(item, NotificationDdbConstants.FIELD_MESSAGE, notification.getMessage());
    putString(item, NotificationDdbConstants.FIELD_DEDUPE_KEY, notification.getDedupeKey());
    putString(item, NotificationDdbConstants.FIELD_METADATA_JSON, notification.getMetadataJson());
    putString(item, NotificationDdbConstants.FIELD_PAYLOAD_JSON, notification.getPayloadJson());
    putInstant(item, NotificationDdbConstants.FIELD_OCCURRED_AT, notification.getOccurredAt());
    putInstant(item, NotificationDdbConstants.FIELD_SCHEDULED_AT, notification.getScheduledAt());
    putInstant(item, NotificationDdbConstants.FIELD_DELIVERED_AT, notification.getDeliveredAt());
    putInstant(item, NotificationDdbConstants.FIELD_READ_AT, notification.getReadAt());
    item.put(
        NotificationDdbConstants.FIELD_IS_READ,
        AttributeValue.fromBool(notification.isRead()));
    putInstant(item, NotificationDdbConstants.FIELD_EXPIRES_AT, notification.getExpiresAt());
    putInstant(item, NotificationDdbConstants.FIELD_CREATED_AT, notification.getCreatedAt());
    putInstant(item, NotificationDdbConstants.FIELD_UPDATED_AT, notification.getUpdatedAt());
    item.put(
        NotificationDdbConstants.FIELD_IS_DELETED,
        AttributeValue.fromBool(notification.isDeleted()));
    putInstant(item, NotificationDdbConstants.FIELD_DELETED_AT, notification.getDeletedAt());

    if (notification.getVer() != null) {
      item.put(
          NotificationDdbConstants.FIELD_VER,
          AttributeValue.fromN(Long.toString(notification.getVer())));
    }

    return item;
  }
}
