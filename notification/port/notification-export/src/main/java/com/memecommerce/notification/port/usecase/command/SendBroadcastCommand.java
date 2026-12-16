package com.memecommerce.notification.port.usecase.command;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.entity.NotificationStatus;
import com.memecommerce.notification.domain.factory.NotificationFactory;
import com.memecommerce.notification.port.usecase.constants.NotificationConstants;
import com.memecommerce.notification.port.usecase.request.SendBroadcastRequest;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SendBroadcastCommand {
  private final String senderSub;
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
  private SendBroadcastCommand(
      String senderSub,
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
    this.senderSub = senderSub;
    this.title = title;
    this.message = message;
    this.channel = channel;
    this.audienceType = audienceType;
    this.targetKey = targetKey;
    this.broadcastId = broadcastId;
    this.severity = severity;
    this.templateCode = templateCode;
    this.dedupeKey = dedupeKey;
    this.metadataJson = metadataJson;
    this.payloadJson = payloadJson;
    this.scheduledAt = scheduledAt;
    this.expiresAt = expiresAt;
  }

  public static SendBroadcastCommand from(SendBroadcastRequest request) {
    return SendBroadcastCommand.builder()
        .senderSub(request.getSub())
        .title(request.getTitle())
        .message(request.getMessage())
        .channel(request.getChannel())
        .audienceType(request.getAudienceType())
        .targetKey(request.getTargetKey())
        .broadcastId(request.getBroadcastId())
        .severity(request.getSeverity())
        .templateCode(request.getTemplateCode())
        .dedupeKey(request.getDedupeKey())
        .metadataJson(request.getMetadataJson())
        .payloadJson(request.getPayloadJson())
        .scheduledAt(request.getScheduledAt())
        .expiresAt(request.getExpiresAt())
        .build();
  }

  public static Notification toNotification(Instant now, SendBroadcastCommand command) {
    Instant effectiveNow = now == null ? Instant.now() : now;
    Instant occurredAt = command.getScheduledAt() == null ? effectiveNow : command.getScheduledAt();

    return Notification.builder()
        .id(UUID.randomUUID().toString())
        .sourceDomain(NotificationConstants.SOURCE_DOMAIN_NOTIFICATION)
        .sourceAggregateType(NotificationConstants.SOURCE_AGGREGATE_TYPE_BROADCAST)
        .sourceAggregateId(command.getBroadcastId())
        .eventType(NotificationFactory.normalizeEventType(
            NotificationConstants.EVENT_TYPE_NOTIFICATION_BROADCAST_REQUESTED))
        .category(NotificationConstants.CATEGORY_NOTIFICATION_BROADCAST)
        .status(NotificationStatus.PENDING)
        .severity(command.getSeverity())
        .audienceType(command.getAudienceType())
        .senderAudienceType(NotificationAudienceType.SYSTEM)
        .channel(command.getChannel())
        .targetKey(command.getTargetKey())
        .senderKey(command.getSenderSub())
        .channelTarget(command.getTargetKey())
        .broadcastId(command.getBroadcastId())
        .templateCode(command.getTemplateCode())
        .title(command.getTitle())
        .message(command.getMessage())
        .dedupeKey(command.getDedupeKey())
        .metadataJson(command.getMetadataJson())
        .payloadJson(command.getPayloadJson())
        .occurredAt(occurredAt)
        .scheduledAt(command.getScheduledAt())
        .expiresAt(command.getExpiresAt())
        .createdAt(effectiveNow)
        .updatedAt(effectiveNow)
        .isDeleted(false)
        .ver(1L)
        .build();
  }
}
