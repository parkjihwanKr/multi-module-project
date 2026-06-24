package com.memecommerce.notification.port.usecase.response;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.entity.NotificationStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetNotificationResponse {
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

  public static GetNotificationResponse from(Notification notification){
    return from(notification, false);
  }

  public static GetNotificationResponse from(Notification notification, boolean optimisticRead){
    if (notification == null) return null;

    Instant responseReadAt = notification.getReadAt();
    if (responseReadAt == null && optimisticRead) {
      responseReadAt = Instant.now();
    }

    return GetNotificationResponse.builder()
        .id(notification.getId())
        .sourceEventId(notification.getSourceEventId())
        .sourceDomain(notification.getSourceDomain())
        .sourceAggregateType(notification.getSourceAggregateType())
        .sourceAggregateId(notification.getSourceAggregateId())
        .eventType(notification.getEventType())
        .category(notification.getCategory())
        .status(notification.getStatus())
        .severity(notification.getSeverity())
        .audienceType(notification.getAudienceType())
        .senderAudienceType(notification.getSenderAudienceType())
        .channel(notification.getChannel())
        .targetKey(notification.getTargetKey())
        .senderKey(notification.getSenderKey())
        .channelTarget(notification.getChannelTarget())
        .broadcastId(notification.getBroadcastId())
        .templateCode(notification.getTemplateCode())
        .title(notification.getTitle())
        .message(notification.getMessage())
        .dedupeKey(notification.getDedupeKey())
        .metadataJson(notification.getMetadataJson())
        .payloadJson(notification.getPayloadJson())
        .occurredAt(notification.getOccurredAt())
        .scheduledAt(notification.getScheduledAt())
        .deliveredAt(notification.getDeliveredAt())
        .readAt(responseReadAt)
        .isRead(responseReadAt != null)
        .expiresAt(notification.getExpiresAt())
        .createdAt(notification.getCreatedAt())
        .updatedAt(notification.getUpdatedAt())
        .build();
  }
}
