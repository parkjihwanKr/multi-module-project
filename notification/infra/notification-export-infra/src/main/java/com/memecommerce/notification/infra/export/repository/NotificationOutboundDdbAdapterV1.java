package com.memecommerce.notification.infra.export.repository;

import com.memecommerce.notification.infra.ddb.outbox.NotificationOutbox;
import com.memecommerce.notification.infra.export.validator.NotificationOutboundValidator;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class NotificationOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String outboxTable;
  private final NotificationOutboundValidator validator;

  public NotificationOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String outboxTable,
      NotificationOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }


  public void createOutbox(CreateNotificationOutboxCommand command, Instant now) {
    validator.validateCreateOutbox(command, now);
    NotificationOutbox outbox =
        NotificationOutbox.builder()
            .sourceEventId(command.getSourceEventId())
            .sourceDomain(command.getSourceDomain())
            .sourceAggregateType(command.getSourceAggregateType())
            .sourceAggregateId(command.getSourceAggregateId())
            .eventType(command.getEventType())
            .category(command.getCategory())
            .audienceType(command.getAudienceType())
            .senderAudienceType(command.getSenderAudienceType())
            .channel(command.getChannel())
            .severity(command.getSeverity())
            .targetKey(command.getTargetKey())
            .senderKey(command.getSenderKey())
            .channelTarget(command.getChannelTarget())
            .templateCode(command.getTemplateCode())
            .title(command.getTitle())
            .message(command.getMessage())
            .dedupeKey(command.getDedupeKey())
            .metadataJson(command.getMetadataJson())
            .payloadJson(command.getPayloadJson())
            .idempotencyKey(command.getIdempotencyKey())
            .createdAt(now)
            .updatedAt(now)
            .occurredAt(now)
            .build();

    dynamoDbClient.putItem(
        PutItemRequest.builder()
            .tableName(outboxTable)
            .item(toItem(outbox))
            .conditionExpression("attribute_not_exists(id)")
            .build());
  }

  private Map<String, AttributeValue> toItem(NotificationOutbox outbox) {
    Map<String, AttributeValue> item = new HashMap<>();
    putString(item, "id", outbox.getId());
    putString(item, "type", outbox.getType().getCode());
    putString(item, "status", outbox.getStatus().getCode());
    putString(item, "sourceEventId", outbox.getSourceEventId());
    putString(item, "sourceDomain", outbox.getSourceDomain());
    putString(item, "sourceAggregateType", outbox.getSourceAggregateType());
    putString(item, "sourceAggregateId", outbox.getSourceAggregateId());
    putString(item, "eventType", outbox.getEventType());
    putString(item, "category", outbox.getCategory());
    putString(
        item,
        "audienceType",
        outbox.getAudienceType() == null ? null : outbox.getAudienceType().getValue());
    putString(
        item,
        "senderAudienceType",
        outbox.getSenderAudienceType() == null
            ? null
            : outbox.getSenderAudienceType().getValue());
    putString(item, "channel", outbox.getChannel() == null ? null : outbox.getChannel().getValue());
    putString(
        item,
        "severity",
        outbox.getSeverity() == null ? null : outbox.getSeverity().getValue());
    putString(item, "targetKey", outbox.getTargetKey());
    putString(item, "senderKey", outbox.getSenderKey());
    putString(item, "channelTarget", outbox.getChannelTarget());
    putString(item, "templateCode", outbox.getTemplateCode());
    putString(item, "title", outbox.getTitle());
    putString(item, "message", outbox.getMessage());
    putString(item, "dedupeKey", outbox.getDedupeKey());
    putString(item, "metadataJson", outbox.getMetadataJson());
    putString(item, "payloadJson", outbox.getPayloadJson());
    putString(item, "idempotencyKey", outbox.getIdempotencyKey());
    item.put("retryCount", AttributeValue.fromN(Integer.toString(outbox.getRetryCount())));
    item.put("maxRetryCount", AttributeValue.fromN(Integer.toString(outbox.getMaxRetryCount())));
    putString(item, "lastError", outbox.getLastError());
    putInstant(item, "occurredAt", outbox.getOccurredAt());
    putInstant(item, "scheduledAt", outbox.getScheduledAt());
    putInstant(item, "createdAt", outbox.getCreatedAt());
    putInstant(item, "updatedAt", outbox.getUpdatedAt());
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
