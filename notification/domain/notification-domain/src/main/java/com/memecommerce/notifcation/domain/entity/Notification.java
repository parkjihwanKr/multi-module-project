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
  private final String targetKey;
  private final String title;
  private final String message;
  private final String dedupeKey;
  private final String metadataJson;
  private final Instant occurredAt;
  private final Instant deliveredAt;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final boolean isDeleted;
  private final Instant deletedAt;
  private final Long ver;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("sourceEventId")
  public String getSourceEventId() {
    return sourceEventId;
  }

  @DynamoDbAttribute("sourceDomain")
  public String getSourceDomain() {
    return sourceDomain;
  }

  @DynamoDbAttribute("sourceAggregateType")
  public String getSourceAggregateType() {
    return sourceAggregateType;
  }

  @DynamoDbAttribute("sourceAggregateId")
  public String getSourceAggregateId() {
    return sourceAggregateId;
  }

  @DynamoDbAttribute("eventType")
  public String getEventType() {
    return eventType;
  }

  @DynamoDbAttribute("category")
  public String getCategory() {
    return category;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = STATUS_CREATED_AT_INDEX)
  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(NotificationStatusConverter.class)
  public NotificationStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("severity")
  @DynamoDbConvertedBy(NotificationSeverityConverter.class)
  public NotificationSeverity getSeverity() {
    return severity;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = AUDIENCE_TYPE_CREATED_AT_INDEX)
  @DynamoDbAttribute("audienceType")
  @DynamoDbConvertedBy(NotificationAudienceTypeConverter.class)
  public NotificationAudienceType getAudienceType() {
    return audienceType;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = TARGET_KEY_CREATED_AT_INDEX)
  @DynamoDbAttribute("targetKey")
  public String getTargetKey() {
    return targetKey;
  }

  @DynamoDbAttribute("title")
  public String getTitle() {
    return title;
  }

  @DynamoDbAttribute("message")
  public String getMessage() {
    return message;
  }

  @DynamoDbAttribute("dedupeKey")
  public String getDedupeKey() {
    return dedupeKey;
  }

  @DynamoDbAttribute("metadataJson")
  public String getMetadataJson() {
    return metadataJson;
  }

  @DynamoDbAttribute("occurredAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getOccurredAt() {
    return occurredAt;
  }

  @DynamoDbAttribute("deliveredAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeliveredAt() {
    return deliveredAt;
  }

  @DynamoDbSecondarySortKey(indexNames = {
      STATUS_CREATED_AT_INDEX,
      AUDIENCE_TYPE_CREATED_AT_INDEX,
      TARGET_KEY_CREATED_AT_INDEX
  })
  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("isDeleted")
  public boolean getIsDeleted() {
    return isDeleted;
  }

  @DynamoDbAttribute("deletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeletedAt() {
    return deletedAt;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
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
    private String targetKey;
    private String title;
    private String message;
    private String dedupeKey;
    private String metadataJson;
    private Instant occurredAt;
    private Instant deliveredAt;
    private Instant createdAt;
    private Instant updatedAt;
    private boolean isDeleted;
    private Instant deletedAt;
    private Long ver;

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) {
      this.id = v;
      return this;
    }

    public Builder sourceEventId(String v) {
      this.sourceEventId = v;
      return this;
    }

    public Builder sourceDomain(String v) {
      this.sourceDomain = v;
      return this;
    }

    public Builder sourceAggregateType(String v) {
      this.sourceAggregateType = v;
      return this;
    }

    public Builder sourceAggregateId(String v) {
      this.sourceAggregateId = v;
      return this;
    }

    public Builder eventType(String v) {
      this.eventType = v;
      return this;
    }

    public Builder category(String v) {
      this.category = v;
      return this;
    }

    public Builder status(NotificationStatus v) {
      this.status = v;
      return this;
    }

    public Builder severity(NotificationSeverity v) {
      this.severity = v;
      return this;
    }

    public Builder audienceType(NotificationAudienceType v) {
      this.audienceType = v;
      return this;
    }

    public Builder targetKey(String v) {
      this.targetKey = v;
      return this;
    }

    public Builder title(String v) {
      this.title = v;
      return this;
    }

    public Builder message(String v) {
      this.message = v;
      return this;
    }

    public Builder dedupeKey(String v) {
      this.dedupeKey = v;
      return this;
    }

    public Builder metadataJson(String v) {
      this.metadataJson = v;
      return this;
    }

    public Builder occurredAt(Instant v) {
      this.occurredAt = v;
      return this;
    }

    public Builder deliveredAt(Instant v) {
      this.deliveredAt = v;
      return this;
    }

    public Builder createdAt(Instant v) {
      this.createdAt = v;
      return this;
    }

    public Builder updatedAt(Instant v) {
      this.updatedAt = v;
      return this;
    }

    public Builder isDeleted(boolean v) {
      this.isDeleted = v;
      return this;
    }

    public Builder deletedAt(Instant v) {
      this.deletedAt = v;
      return this;
    }

    public Builder ver(Long v) {
      this.ver = v;
      return this;
    }

    public Notification build() {
      return new Notification(
          id,
          sourceEventId,
          sourceDomain,
          sourceAggregateType,
          sourceAggregateId,
          eventType,
          category,
          status,
          severity,
          audienceType,
          targetKey,
          title,
          message,
          dedupeKey,
          metadataJson,
          occurredAt,
          deliveredAt,
          createdAt,
          updatedAt,
          isDeleted,
          deletedAt,
          ver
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
        .targetKey(targetKey)
        .title(title)
        .message(message)
        .dedupeKey(dedupeKey)
        .metadataJson(metadataJson)
        .occurredAt(occurredAt)
        .deliveredAt(deliveredAt)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt)
        .ver(ver);
  }
}