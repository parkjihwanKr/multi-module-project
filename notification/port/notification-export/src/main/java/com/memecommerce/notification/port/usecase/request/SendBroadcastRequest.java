package com.memecommerce.notification.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SendBroadcastRequest {

  private final String sub;
  private final String title;
  private final String message;
  private final NotificationChannel channel;
  private final NotificationAudienceType audienceType;
  private final String targetKey;
  private final String broadcastId;
  private final NotificationSeverity severity;
  private final String templateCode;
  private final String dedupeKey;
  private final String metadataJson;
  private final String payloadJson;
  private final Instant scheduledAt;
  private final Instant expiresAt;

  @Builder
  private SendBroadcastRequest(
      String sub,
      String title,
      String message,
      NotificationChannel channel,
      NotificationAudienceType audienceType,
      String targetKey,
      String broadcastId,
      NotificationSeverity severity,
      String templateCode,
      String dedupeKey,
      String metadataJson,
      String payloadJson,
      Instant scheduledAt,
      Instant expiresAt
  ) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.title = ValidationAssert.requireNonBlank("title", title);
    this.message = ValidationAssert.requireNonBlank("message", message);
    this.channel = ValidationAssert.requireNonNull("channel", channel);
    this.audienceType = ValidationAssert.requireNonNull("audienceType", audienceType);
    this.targetKey = ValidationAssert.requireNonBlank("targetKey", targetKey);
    this.broadcastId = ValidationAssert.requireNonBlank("broadcastId", broadcastId);
    this.severity = severity == null ? NotificationSeverity.NORMAL : severity;
    this.templateCode = templateCode;
    this.dedupeKey = dedupeKey;
    this.metadataJson = metadataJson;
    this.payloadJson = payloadJson;
    this.scheduledAt = scheduledAt;
    this.expiresAt = expiresAt;
  }

  public static SendBroadcastRequest of(
      String sub,
      String title,
      String message,
      NotificationChannel channel,
      NotificationAudienceType audienceType,
      String targetKey,
      String broadcastId,
      NotificationSeverity severity,
      String templateCode,
      String dedupeKey,
      String metadataJson,
      String payloadJson,
      Instant scheduledAt,
      Instant expiresAt
  ) {
    return SendBroadcastRequest.builder()
        .sub(sub)
        .title(title)
        .message(message)
        .channel(channel)
        .audienceType(audienceType)
        .targetKey(targetKey)
        .broadcastId(broadcastId)
        .severity(severity)
        .templateCode(templateCode)
        .dedupeKey(dedupeKey)
        .metadataJson(metadataJson)
        .payloadJson(payloadJson)
        .scheduledAt(scheduledAt)
        .expiresAt(expiresAt)
        .build();
  }
}
