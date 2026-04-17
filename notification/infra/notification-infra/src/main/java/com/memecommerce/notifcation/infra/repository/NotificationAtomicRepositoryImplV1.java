package com.memecommerce.notifcation.infra.repository;

import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.infra.validator.NotificationValidator;
import com.memecommerce.notifcation.port.repository.NotificationAtomicRepositoryV1;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

@RequiredArgsConstructor
public class NotificationAtomicRepositoryImplV1 implements NotificationAtomicRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final NotificationValidator validator;

  @Override
  public void create(Notification notification) {
    validator.validateCreate(notification);
    dynamoDbClient.putItem(
        PutItemRequest.builder()
            .tableName(table)
            .conditionExpression("attribute_not_exists(#id)")
            .expressionAttributeNames(Map.of("#id", "id"))
            .item(toItem(notification))
            .build()
    );
  }

  private Map<String, AttributeValue> toItem(Notification notification) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, "id", notification.getId());
    putString(item, "sourceEventId", notification.getSourceEventId());
    putString(item, "sourceDomain", notification.getSourceDomain());
    putString(item, "sourceAggregateType", notification.getSourceAggregateType());
    putString(item, "sourceAggregateId", notification.getSourceAggregateId());
    putString(item, "eventType", notification.getEventType());
    putString(item, "category", notification.getCategory());
    putString(item, "status", notification.getStatus() == null ? null : notification.getStatus().getValue());
    putString(item, "severity", notification.getSeverity() == null ? null : notification.getSeverity().getValue());
    putString(item, "audienceType", notification.getAudienceType() == null ? null : notification.getAudienceType().getValue());
    putString(item, "senderAudienceType", notification.getSenderAudienceType() == null ? null : notification.getSenderAudienceType().getValue());
    putString(item, "channel", notification.getChannel() == null ? null : notification.getChannel().getValue());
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
    putInstant(item, "expiresAt", notification.getExpiresAt());
    putInstant(item, "createdAt", notification.getCreatedAt());
    putInstant(item, "updatedAt", notification.getUpdatedAt());
    item.put("isDeleted", AttributeValue.fromBool(notification.getIsDeleted()));
    putInstant(item, "deletedAt", notification.getDeletedAt());
    if (notification.getVer() != null) {
      item.put("ver", AttributeValue.fromN(Long.toString(notification.getVer())));
    }
    return item;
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
