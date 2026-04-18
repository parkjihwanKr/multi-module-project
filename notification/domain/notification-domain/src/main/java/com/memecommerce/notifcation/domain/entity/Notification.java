package com.memecommerce.notifcation.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@AllArgsConstructor
@DynamoDbImmutable(builder = Notification.Builder.class)
public final class Notification {
  public static final String STATUS_CREATED_AT_INDEX = "StatusCreatedAtIndex";
  public static final String AUDIENCE_TYPE_CREATED_AT_INDEX = "AudienceTypeCreatedAtIndex";
  public static final String TARGET_KEY_CREATED_AT_INDEX = "TargetKeyCreatedAtIndex";
  public static final String BROADCAST_ID_CREATED_AT_INDEX = "BroadcastIdCreatedAtIndex";
  public static final String CHANNEL_STATUS_CREATED_AT_INDEX = "ChannelStatusCreatedAtIndex";

  private final String id;
  private final String sourceEventId;
  private final String sourceDomain;
  private final String sourceAggregateType;
  private final String sourceAggregateId;
  private final String eventType;
  private final String category;
  private final NotificationStatus status;
  private final NotificationSeverity severity;
  private final NotificationAudienceType audienceType;
  private final NotificationAudienceType senderAudienceType;
  private final NotificationChannel channel;
  private final String targetKey;
  private final String senderKey;
  private final String channelTarget;
  private final String broadcastId;
  private final String templateCode;
  private final String title;
  private final String message;
  private final String dedupeKey;
  private final String metadataJson;
  private final String payloadJson;
  private final Instant occurredAt;
  private final Instant scheduledAt;
  private final Instant deliveredAt;
  private final Instant readAt;
  private final Instant expiresAt;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final boolean isDeleted;
  private final Instant deletedAt;
  private final Long ver;
  private final String sub;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("sourceEventId")
  public String getSourceEventId() { return sourceEventId; }

  @DynamoDbAttribute("sourceDomain")
  public String getSourceDomain() { return sourceDomain; }

  @DynamoDbAttribute("sourceAggregateType")
  public String getSourceAggregateType() { return sourceAggregateType; }

  @DynamoDbAttribute("sourceAggregateId")
  public String getSourceAggregateId() { return sourceAggregateId; }

  @DynamoDbAttribute("eventType")
  public String getEventType() { return eventType; }

  @DynamoDbAttribute("category")
  public String getCategory() { return category; }

  @DynamoDbSecondaryPartitionKey(indexNames = STATUS_CREATED_AT_INDEX)
  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(NotificationStatusConverter.class)
  public NotificationStatus getStatus() { return status; }

  @DynamoDbAttribute("severity")
  @DynamoDbConvertedBy(NotificationSeverityConverter.class)
  public NotificationSeverity getSeverity() { return severity; }

  @DynamoDbSecondaryPartitionKey(indexNames = AUDIENCE_TYPE_CREATED_AT_INDEX)
  @DynamoDbAttribute("audienceType")
  @DynamoDbConvertedBy(NotificationAudienceTypeConverter.class)
  public NotificationAudienceType getAudienceType() { return audienceType; }

  @DynamoDbAttribute("senderAudienceType")
  @DynamoDbConvertedBy(NotificationAudienceTypeConverter.class)
  public NotificationAudienceType getSenderAudienceType() { return senderAudienceType; }

  @DynamoDbSecondaryPartitionKey(indexNames = CHANNEL_STATUS_CREATED_AT_INDEX)
  @DynamoDbAttribute("channel")
  @DynamoDbConvertedBy(NotificationChannelConverter.class)
  public NotificationChannel getChannel() { return channel; }

  @DynamoDbSecondaryPartitionKey(indexNames = TARGET_KEY_CREATED_AT_INDEX)
  @DynamoDbAttribute("targetKey")
  public String getTargetKey() { return targetKey; }

  @DynamoDbAttribute("senderKey")
  public String getSenderKey() { return senderKey; }

  @DynamoDbAttribute("channelTarget")
  public String getChannelTarget() { return channelTarget; }

  @DynamoDbSecondaryPartitionKey(indexNames = BROADCAST_ID_CREATED_AT_INDEX)
  @DynamoDbAttribute("broadcastId")
  public String getBroadcastId() { return broadcastId; }

  @DynamoDbAttribute("templateCode")
  public String getTemplateCode() { return templateCode; }

  @DynamoDbAttribute("title")
  public String getTitle() { return title; }

  @DynamoDbAttribute("message")
  public String getMessage() { return message; }

  @DynamoDbAttribute("dedupeKey")
  public String getDedupeKey() { return dedupeKey; }

  @DynamoDbAttribute("metadataJson")
  public String getMetadataJson() { return metadataJson; }

  @DynamoDbAttribute("payloadJson")
  public String getPayloadJson() { return payloadJson; }

  @DynamoDbAttribute("occurredAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getOccurredAt() { return occurredAt; }

  @DynamoDbAttribute("scheduledAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getScheduledAt() { return scheduledAt; }

  @DynamoDbAttribute("deliveredAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeliveredAt() { return deliveredAt; }

  @DynamoDbAttribute("readAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getReadAt() { return readAt; }

  @DynamoDbAttribute("expiresAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getExpiresAt() { return expiresAt; }

  @DynamoDbSecondarySortKey(indexNames = {
      STATUS_CREATED_AT_INDEX,
      AUDIENCE_TYPE_CREATED_AT_INDEX,
      TARGET_KEY_CREATED_AT_INDEX,
      BROADCAST_ID_CREATED_AT_INDEX,
      CHANNEL_STATUS_CREATED_AT_INDEX
  })
  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbAttribute("isDeleted")
  public boolean isDeleted() { return isDeleted; }

  @DynamoDbAttribute("deletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeletedAt() { return deletedAt; }

  @DynamoDbVersionAttribute
  public Long getVer() { return ver; }

  @DynamoDbAttribute("sub")
  public String getSub() { return sub; }

  public static final class Builder {
    private String id;
    private String sourceEventId;
    private String sourceDomain;
    private String sourceAggregateType;
    private String sourceAggregateId;
    private String eventType;
    private String category;
    private NotificationStatus status;
    private NotificationSeverity severity;
    private NotificationAudienceType audienceType;
    private NotificationAudienceType senderAudienceType;
    private NotificationChannel channel;
    private String targetKey;
    private String senderKey;
    private String channelTarget;
    private String broadcastId;
    private String templateCode;
    private String title;
    private String message;
    private String dedupeKey;
    private String metadataJson;
    private String payloadJson;
    private Instant occurredAt;
    private Instant scheduledAt;
    private Instant deliveredAt;
    private Instant readAt;
    private Instant expiresAt;
    private Instant createdAt;
    private Instant updatedAt;
    private boolean isDeleted;
    private Instant deletedAt;
    private Long ver;
    private String sub;

    public Builder() {}

    public static Builder builder() { return new Builder(); }
    public Builder id(String v) { this.id = v; return this; }
    public Builder sourceEventId(String v) { this.sourceEventId = v; return this; }
    public Builder sourceDomain(String v) { this.sourceDomain = v; return this; }
    public Builder sourceAggregateType(String v) { this.sourceAggregateType = v; return this; }
    public Builder sourceAggregateId(String v) { this.sourceAggregateId = v; return this; }
    public Builder eventType(String v) { this.eventType = v; return this; }
    public Builder category(String v) { this.category = v; return this; }
    public Builder status(NotificationStatus v) { this.status = v; return this; }
    public Builder severity(NotificationSeverity v) { this.severity = v; return this; }
    public Builder audienceType(NotificationAudienceType v) { this.audienceType = v; return this; }
    public Builder senderAudienceType(NotificationAudienceType v) { this.senderAudienceType = v; return this; }
    public Builder channel(NotificationChannel v) { this.channel = v; return this; }
    public Builder targetKey(String v) { this.targetKey = v; return this; }
    public Builder senderKey(String v) { this.senderKey = v; return this; }
    public Builder channelTarget(String v) { this.channelTarget = v; return this; }
    public Builder broadcastId(String v) { this.broadcastId = v; return this; }
    public Builder templateCode(String v) { this.templateCode = v; return this; }
    public Builder title(String v) { this.title = v; return this; }
    public Builder message(String v) { this.message = v; return this; }
    public Builder dedupeKey(String v) { this.dedupeKey = v; return this; }
    public Builder metadataJson(String v) { this.metadataJson = v; return this; }
    public Builder payloadJson(String v) { this.payloadJson = v; return this; }
    public Builder occurredAt(Instant v) { this.occurredAt = v; return this; }
    public Builder scheduledAt(Instant v) { this.scheduledAt = v; return this; }
    public Builder deliveredAt(Instant v) { this.deliveredAt = v; return this; }
    public Builder readAt(Instant v) { this.readAt = v; return this; }
    public Builder expiresAt(Instant v) { this.expiresAt = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder isDeleted(boolean v) { this.isDeleted = v; return this; }
    public Builder deletedAt(Instant v) { this.deletedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }
    public Builder sub(String v) { this.sub = v; return this; }
    public Notification build() {
      return new Notification(
          id, sourceEventId, sourceDomain, sourceAggregateType, sourceAggregateId,
          eventType, category, status, severity, audienceType, senderAudienceType, channel,
          targetKey, senderKey, channelTarget, broadcastId, templateCode,
          title, message, dedupeKey, metadataJson, payloadJson,
          occurredAt, scheduledAt, deliveredAt, readAt, expiresAt,
          createdAt, updatedAt, isDeleted, deletedAt, ver, sub
      );
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .sourceEventId(sourceEventId)
        .sourceDomain(sourceDomain)
        .sourceAggregateType(sourceAggregateType)
        .sourceAggregateId(sourceAggregateId)
        .eventType(eventType)
        .category(category)
        .status(status)
        .severity(severity)
        .audienceType(audienceType)
        .senderAudienceType(senderAudienceType)
        .channel(channel)
        .targetKey(targetKey)
        .senderKey(senderKey)
        .channelTarget(channelTarget)
        .broadcastId(broadcastId)
        .templateCode(templateCode)
        .title(title)
        .message(message)
        .dedupeKey(dedupeKey)
        .metadataJson(metadataJson)
        .payloadJson(payloadJson)
        .occurredAt(occurredAt)
        .scheduledAt(scheduledAt)
        .deliveredAt(deliveredAt)
        .readAt(readAt)
        .expiresAt(expiresAt)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt)
        .ver(ver);
  }
}
