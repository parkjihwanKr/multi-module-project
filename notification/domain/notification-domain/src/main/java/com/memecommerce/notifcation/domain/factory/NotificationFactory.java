package com.memecommerce.notifcation.domain.factory;

import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.domain.entity.NotificationAudienceType;
import com.memecommerce.notifcation.domain.entity.NotificationChannel;
import com.memecommerce.notifcation.domain.entity.NotificationSeverity;
import com.memecommerce.notifcation.domain.entity.NotificationStatus;
import java.time.Instant;
import java.util.UUID;

public class NotificationFactory {

  public static Notification of(
      Instant now, String sourceDomain, String sourceAggregateType,
      String sourceAggregateId, String eventType, String category,
      NotificationAudienceType audienceType, NotificationAudienceType senderAudienceType,
      NotificationChannel channel, NotificationSeverity severity,
      String targetKey, String senderKey, String channelTarget,
      String templateCode, String title, String message,
      String dedupeKey, String metadataJson, String payloadJson) {
    Instant effectiveNow = now == null ? Instant.now() : now;
    NotificationChannel effectiveChannel =
        channel == null ? NotificationChannel.IN_APP : channel;
    NotificationSeverity effectiveSeverity =
        severity == null ? NotificationSeverity.NORMAL : severity;
    NotificationAudienceType effectiveSenderAudienceType =
        senderAudienceType == null ? NotificationAudienceType.USER : senderAudienceType;

    return Notification.Builder.builder()
        .id(UUID.randomUUID().toString())
        .sourceDomain(sourceDomain)
        .sourceAggregateType(sourceAggregateType)
        .sourceAggregateId(sourceAggregateId)
        .eventType(eventType)
        .category(category)
        .status(NotificationStatus.PENDING)
        .severity(effectiveSeverity)
        .audienceType(audienceType)
        .senderAudienceType(effectiveSenderAudienceType)
        .channel(effectiveChannel)
        .targetKey(targetKey)
        .senderKey(senderKey)
        .channelTarget(channelTarget)
        .templateCode(templateCode)
        .title(title)
        .message(message)
        .dedupeKey(dedupeKey)
        .metadataJson(metadataJson)
        .payloadJson(payloadJson)
        .occurredAt(effectiveNow)
        .createdAt(effectiveNow)
        .updatedAt(effectiveNow)
        .isDeleted(false)
        .ver(1L)
        .build();
  }
}