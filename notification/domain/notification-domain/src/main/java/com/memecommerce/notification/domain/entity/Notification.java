package com.memecommerce.notification.domain.entity;

import java.time.Instant;

public final class Notification {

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
  private final boolean isRead;
  private final Instant expiresAt;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final boolean isDeleted;
  private final Instant deletedAt;
  private final Long ver;
  private final String sub;

  private Notification(
      String id,
      String sourceEventId,
      String sourceDomain,
      String sourceAggregateType,
      String sourceAggregateId,
      String eventType,
      String category,
      NotificationStatus status,
      NotificationSeverity severity,
      NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType,
      NotificationChannel channel,
      String targetKey,
      String senderKey,
      String channelTarget,
      String broadcastId,
      String templateCode,
      String title,
      String message,
      String dedupeKey,
      String metadataJson,
      String payloadJson,
      Instant occurredAt,
      Instant scheduledAt,
      Instant deliveredAt,
      Instant readAt,
      boolean isRead,
      Instant expiresAt,
      Instant createdAt,
      Instant updatedAt,
      boolean isDeleted,
      Instant deletedAt,
      Long ver,
      String sub
  ) {
    this.id = id;
    this.sourceEventId = sourceEventId;
    this.sourceDomain = sourceDomain;
    this.sourceAggregateType = sourceAggregateType;
    this.sourceAggregateId = sourceAggregateId;
    this.eventType = eventType;
    this.category = category;
    this.status = status;
    this.severity = severity;
    this.audienceType = audienceType;
    this.senderAudienceType = senderAudienceType;
    this.channel = channel;
    this.targetKey = targetKey;
    this.senderKey = senderKey;
    this.channelTarget = channelTarget;
    this.broadcastId = broadcastId;
    this.templateCode = templateCode;
    this.title = title;
    this.message = message;
    this.dedupeKey = dedupeKey;
    this.metadataJson = metadataJson;
    this.payloadJson = payloadJson;
    this.occurredAt = occurredAt;
    this.scheduledAt = scheduledAt;
    this.deliveredAt = deliveredAt;
    this.readAt = readAt;
    this.isRead = isRead;
    this.expiresAt = expiresAt;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.isDeleted = isDeleted;
    this.deletedAt = deletedAt;
    this.ver = ver;
    this.sub = sub;
  }

  public String getId() { return id; }
  public String getSourceEventId() { return sourceEventId; }
  public String getSourceDomain() { return sourceDomain; }
  public String getSourceAggregateType() { return sourceAggregateType; }
  public String getSourceAggregateId() { return sourceAggregateId; }
  public String getEventType() { return eventType; }
  public String getCategory() { return category; }
  public NotificationStatus getStatus() { return status; }
  public NotificationSeverity getSeverity() { return severity; }
  public NotificationAudienceType getAudienceType() { return audienceType; }
  public NotificationAudienceType getSenderAudienceType() { return senderAudienceType; }
  public NotificationChannel getChannel() { return channel; }
  public String getTargetKey() { return targetKey; }
  public String getSenderKey() { return senderKey; }
  public String getChannelTarget() { return channelTarget; }
  public String getBroadcastId() { return broadcastId; }
  public String getTemplateCode() { return templateCode; }
  public String getTitle() { return title; }
  public String getMessage() { return message; }
  public String getDedupeKey() { return dedupeKey; }
  public String getMetadataJson() { return metadataJson; }
  public String getPayloadJson() { return payloadJson; }
  public Instant getOccurredAt() { return occurredAt; }
  public Instant getScheduledAt() { return scheduledAt; }
  public Instant getDeliveredAt() { return deliveredAt; }
  public Instant getReadAt() { return readAt; }
  public boolean isRead() { return isRead; }
  public Instant getExpiresAt() { return expiresAt; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
  public boolean isDeleted() { return isDeleted; }
  public Instant getDeletedAt() { return deletedAt; }
  public Long getVer() { return ver; }
  public String getSub() { return sub; }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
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
        .isRead(isRead)
        .expiresAt(expiresAt)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt)
        .ver(ver)
        .sub(sub);
  }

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
    private boolean isRead;
    private Instant expiresAt;
    private Instant createdAt;
    private Instant updatedAt;
    private boolean isDeleted;
    private Instant deletedAt;
    private Long ver;
    private String sub;

    private Builder() {
    }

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
    public Builder isRead(boolean v) { this.isRead = v; return this; }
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
          occurredAt, scheduledAt, deliveredAt, readAt, isRead, expiresAt,
          createdAt, updatedAt, isDeleted, deletedAt, ver, sub
      );
    }
  }
}
