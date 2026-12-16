package com.memecommerce.notification.domain.factory;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.entity.NotificationStatus;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public class NotificationFactory {
  private static final Pattern EVENT_TYPE_PATTERN =
      Pattern.compile("^[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)+$");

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
    String normalizedEventType = normalizeEventType(eventType);

    return Notification.builder()
        .id(UUID.randomUUID().toString())
        .sourceDomain(sourceDomain)
        .sourceAggregateType(sourceAggregateType)
        .sourceAggregateId(sourceAggregateId)
        .eventType(normalizedEventType)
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
        .isRead(false)
        .isDeleted(false)
        .ver(1L)
        .build();
  }

  public static String normalizeEventType(String eventType) {
    if (eventType == null || eventType.isBlank()) {
      throw new IllegalArgumentException("eventType must not be blank");
    }
    String normalized = eventType.trim().toUpperCase(Locale.ROOT);
    if (!EVENT_TYPE_PATTERN.matcher(normalized).matches()) {
      throw new IllegalArgumentException(
          "eventType must follow DOMAIN_SPECIAL_METHOD format: " + eventType);
    }
    return normalized;
  }
}
