package com.memecommerce.notification.infra.ddb.outbox;

import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import java.time.Instant;

public final class NotificationOutbox {
  private static final int DEFAULT_MAX_RETRY_COUNT = 3;
  private static final String DEFAULT_TYPE = "NOTIFICATION_SEND";
  private static final String DEFAULT_STATUS = "PENDING";

  private final String id;
  private final NotificationOutboxType type;
  private final NotificationOutboxStatus status;
  private final String sourceEventId;
  private final String sourceDomain;
  private final String sourceAggregateType;
  private final String sourceAggregateId;
  private final String eventType;
  private final String category;
  private final NotificationAudienceType audienceType;
  private final NotificationAudienceType senderAudienceType;
  private final NotificationChannel channel;
  private final NotificationSeverity severity;
  private final String targetKey;
  private final String senderKey;
  private final String channelTarget;
  private final String templateCode;
  private final String title;
  private final String message;
  private final String dedupeKey;
  private final String metadataJson;
  private final String payloadJson;
  private final String idempotencyKey;
  private final int retryCount;
  private final int maxRetryCount;
  private final String lastError;
  private final Instant occurredAt;
  private final Instant scheduledAt;
  private final Instant createdAt;
  private final Instant updatedAt;

  private NotificationOutbox(Builder builder) {
    this.id = builder.id;
    this.type = NotificationOutboxType.from(builder.type);
    this.status = NotificationOutboxStatus.from(builder.status);
    this.sourceEventId = builder.sourceEventId;
    this.sourceDomain = builder.sourceDomain;
    this.sourceAggregateType = builder.sourceAggregateType;
    this.sourceAggregateId = builder.sourceAggregateId;
    this.eventType = builder.eventType;
    this.category = builder.category;
    this.audienceType = builder.audienceType;
    this.senderAudienceType = builder.senderAudienceType;
    this.channel = builder.channel;
    this.severity = builder.severity;
    this.targetKey = builder.targetKey;
    this.senderKey = builder.senderKey;
    this.channelTarget = builder.channelTarget;
    this.templateCode = builder.templateCode;
    this.title = builder.title;
    this.message = builder.message;
    this.dedupeKey = builder.dedupeKey;
    this.metadataJson = builder.metadataJson;
    this.payloadJson = builder.payloadJson;
    this.idempotencyKey = builder.idempotencyKey;
    this.retryCount = builder.retryCount;
    this.maxRetryCount = builder.maxRetryCount;
    this.lastError = builder.lastError;
    this.occurredAt = builder.occurredAt;
    this.scheduledAt = builder.scheduledAt;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
  }

  public static NotificationOutbox send(
      String sourceDomain,
      String sourceAggregateType,
      String sourceAggregateId,
      String eventType,
      String category,
      NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType,
      NotificationChannel channel,
      NotificationSeverity severity,
      String targetKey,
      String senderKey,
      String channelTarget,
      String templateCode,
      String title,
      String message,
      String dedupeKey,
      String metadataJson,
      String payloadJson,
      String idempotencyKey,
      Instant now) {
    return builder()
        .id(sendOutboxId(idempotencyKey))
        .type(DEFAULT_TYPE)
        .status(DEFAULT_STATUS)
        .sourceDomain(sourceDomain)
        .sourceAggregateType(sourceAggregateType)
        .sourceAggregateId(sourceAggregateId)
        .eventType(eventType)
        .category(category)
        .audienceType(audienceType)
        .senderAudienceType(senderAudienceType)
        .channel(channel)
        .severity(severity)
        .targetKey(targetKey)
        .senderKey(senderKey)
        .channelTarget(channelTarget)
        .templateCode(templateCode)
        .title(title)
        .message(message)
        .dedupeKey(dedupeKey)
        .metadataJson(metadataJson)
        .payloadJson(payloadJson)
        .idempotencyKey(idempotencyKey)
        .retryCount(0)
        .maxRetryCount(DEFAULT_MAX_RETRY_COUNT)
        .lastError("")
        .occurredAt(now)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }

  public static NotificationOutbox of(
      String id,
      String type,
      String status,
      String sourceEventId,
      String sourceDomain,
      String sourceAggregateType,
      String sourceAggregateId,
      String eventType,
      String category,
      NotificationAudienceType audienceType,
      NotificationAudienceType senderAudienceType,
      NotificationChannel channel,
      NotificationSeverity severity,
      String targetKey,
      String senderKey,
      String channelTarget,
      String templateCode,
      String title,
      String message,
      String dedupeKey,
      String metadataJson,
      String payloadJson,
      String idempotencyKey,
      int retryCount,
      int maxRetryCount,
      String lastError,
      Instant occurredAt,
      Instant scheduledAt,
      Instant createdAt,
      Instant updatedAt) {
    return builder()
        .id(id)
        .type(type)
        .status(status)
        .sourceEventId(sourceEventId)
        .sourceDomain(sourceDomain)
        .sourceAggregateType(sourceAggregateType)
        .sourceAggregateId(sourceAggregateId)
        .eventType(eventType)
        .category(category)
        .audienceType(audienceType)
        .senderAudienceType(senderAudienceType)
        .channel(channel)
        .severity(severity)
        .targetKey(targetKey)
        .senderKey(senderKey)
        .channelTarget(channelTarget)
        .templateCode(templateCode)
        .title(title)
        .message(message)
        .dedupeKey(dedupeKey)
        .metadataJson(metadataJson)
        .payloadJson(payloadJson)
        .idempotencyKey(idempotencyKey)
        .retryCount(retryCount)
        .maxRetryCount(maxRetryCount)
        .lastError(lastError)
        .occurredAt(occurredAt)
        .scheduledAt(scheduledAt)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .build();
  }

  public static String sendOutboxId(String idempotencyKey) {
    return DEFAULT_TYPE + "#" + requireText("idempotencyKey", idempotencyKey);
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getId() {
    return id;
  }

  public NotificationOutboxType getType() {
    return type;
  }

  public NotificationOutboxStatus getStatus() {
    return status;
  }

  public String getSourceEventId() {
    return sourceEventId;
  }

  public String getSourceDomain() {
    return sourceDomain;
  }

  public String getSourceAggregateType() {
    return sourceAggregateType;
  }

  public String getSourceAggregateId() {
    return sourceAggregateId;
  }

  public String getEventType() {
    return eventType;
  }

  public String getCategory() {
    return category;
  }

  public NotificationAudienceType getAudienceType() {
    return audienceType;
  }

  public NotificationAudienceType getSenderAudienceType() {
    return senderAudienceType;
  }

  public NotificationChannel getChannel() {
    return channel;
  }

  public NotificationSeverity getSeverity() {
    return severity;
  }

  public String getTargetKey() {
    return targetKey;
  }

  public String getSenderKey() {
    return senderKey;
  }

  public String getChannelTarget() {
    return channelTarget;
  }

  public String getTemplateCode() {
    return templateCode;
  }

  public String getTitle() {
    return title;
  }

  public String getMessage() {
    return message;
  }

  public String getDedupeKey() {
    return dedupeKey;
  }

  public String getMetadataJson() {
    return metadataJson;
  }

  public String getPayloadJson() {
    return payloadJson;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public int getRetryCount() {
    return retryCount;
  }

  public int getMaxRetryCount() {
    return maxRetryCount;
  }

  public String getLastError() {
    return lastError;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }

  public Instant getScheduledAt() {
    return scheduledAt;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value.trim();
  }

  public static final class Builder {
    private String id;
    private String type;
    private String status;
    private String sourceEventId;
    private String sourceDomain;
    private String sourceAggregateType;
    private String sourceAggregateId;
    private String eventType;
    private String category;
    private NotificationAudienceType audienceType;
    private NotificationAudienceType senderAudienceType;
    private NotificationChannel channel;
    private NotificationSeverity severity;
    private String targetKey;
    private String senderKey;
    private String channelTarget;
    private String templateCode;
    private String title;
    private String message;
    private String dedupeKey;
    private String metadataJson;
    private String payloadJson;
    private String idempotencyKey;
    private int retryCount;
    private int maxRetryCount = DEFAULT_MAX_RETRY_COUNT;
    private String lastError = "";
    private Instant occurredAt;
    private Instant scheduledAt;
    private Instant createdAt;
    private Instant updatedAt;

    private Builder() {}

    public Builder id(String v) { this.id = v; return this; }
    public Builder type(String v) { this.type = v; return this; }
    public Builder status(String v) { this.status = v; return this; }
    public Builder sourceEventId(String v) { this.sourceEventId = v; return this; }
    public Builder sourceDomain(String v) { this.sourceDomain = v; return this; }
    public Builder sourceAggregateType(String v) { this.sourceAggregateType = v; return this; }
    public Builder sourceAggregateId(String v) { this.sourceAggregateId = v; return this; }
    public Builder eventType(String v) { this.eventType = v; return this; }
    public Builder category(String v) { this.category = v; return this; }
    public Builder audienceType(NotificationAudienceType v) { this.audienceType = v; return this; }
    public Builder senderAudienceType(NotificationAudienceType v) { this.senderAudienceType = v; return this; }
    public Builder channel(NotificationChannel v) { this.channel = v; return this; }
    public Builder severity(NotificationSeverity v) { this.severity = v; return this; }
    public Builder targetKey(String v) { this.targetKey = v; return this; }
    public Builder senderKey(String v) { this.senderKey = v; return this; }
    public Builder channelTarget(String v) { this.channelTarget = v; return this; }
    public Builder templateCode(String v) { this.templateCode = v; return this; }
    public Builder title(String v) { this.title = v; return this; }
    public Builder message(String v) { this.message = v; return this; }
    public Builder dedupeKey(String v) { this.dedupeKey = v; return this; }
    public Builder metadataJson(String v) { this.metadataJson = v; return this; }
    public Builder payloadJson(String v) { this.payloadJson = v; return this; }
    public Builder idempotencyKey(String v) { this.idempotencyKey = v; return this; }
    public Builder retryCount(int v) { this.retryCount = v; return this; }
    public Builder maxRetryCount(int v) { this.maxRetryCount = v; return this; }
    public Builder lastError(String v) { this.lastError = v; return this; }
    public Builder occurredAt(Instant v) { this.occurredAt = v; return this; }
    public Builder scheduledAt(Instant v) { this.scheduledAt = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }

    public NotificationOutbox build() {
      if (createdAt == null) createdAt = Instant.now();
      if (updatedAt == null) updatedAt = createdAt;
      if (occurredAt == null) occurredAt = createdAt;
      if (id == null || id.isBlank()) id = sendOutboxId(idempotencyKey);
      if (type == null || type.isBlank()) type = DEFAULT_TYPE;
      if (status == null || status.isBlank()) status = DEFAULT_STATUS;
      return new NotificationOutbox(this);
    }
  }
}
