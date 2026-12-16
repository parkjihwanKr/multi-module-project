package com.memecommerce.notification.infra.consumer.event.service;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationStatus;
import com.memecommerce.notification.infra.consumer.event.repository.NotificationConsumerEventDdbAdapterV1;
import com.memecommerce.notification.infra.ddb.outbox.NotificationOutbox;
import com.memecommerce.notification.port.consumer.event.service.NotificationConsumerEventServiceV1;
import com.memecommerce.notification.port.consumer.event.usecase.message.NotificationOutboxQueueMessage;
import com.memecommerce.notification.port.consumer.event.usecase.type.NotificationOutboxActionType;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationConsumerEventServiceImplV1 implements NotificationConsumerEventServiceV1 {
  private final Clock clock;
  private final NotificationConsumerEventDdbAdapterV1 adapter;

  @Override
  public void consume(NotificationOutboxQueueMessage message) {
    if (message == null || message.notificationId() == null || message.notificationId().isBlank()) {
      return;
    }

    if (message.actionType() == NotificationOutboxActionType.NOTIFICATION_MARK_READ) {
      markRead(message.notificationId());
      return;
    }

    if (message.actionType() == NotificationOutboxActionType.NOTIFICATION_SOFT_DELETE) {
      handleSoftDelete(message.notificationId());
      return;
    }

    processDelivery(message.notificationId());
  }

  private void processDelivery(String outboxId) {
    NotificationOutbox outbox = adapter.getOutboxById(outboxId).orElse(null);
    if (outbox == null || outbox.getStatus().isFinalStatus()) {
      return;
    }

    Instant now = Instant.now(clock);
    if (!adapter.tryMarkOutboxProcessing(outboxId, now)) {
      NotificationOutbox latest = adapter.getOutboxById(outboxId).orElse(null);
      if (latest == null || latest.getStatus().isFinalStatus()) {
        return;
      }
    }

    try {
      Notification notification = toNotification(outbox, now);
      adapter.createNotificationIfAbsent(notification);

      if (notification.getChannel() != NotificationChannel.IN_APP) {
        adapter.markOutboxFailed(outboxId, "Unsupported notification channel", now);
        return;
      }

      deliverNotification(notification.getId(), now);
      adapter.markOutboxDone(outboxId, now);
    } catch (Exception e) {
      adapter.markOutboxFailed(outboxId, e.getMessage(), Instant.now(clock));
      throw e;
    }
  }

  private Notification toNotification(NotificationOutbox outbox, Instant now) {
    return Notification.builder()
        .id(outbox.getId())
        .sourceEventId(outbox.getSourceEventId())
        .sourceDomain(outbox.getSourceDomain())
        .sourceAggregateType(outbox.getSourceAggregateType())
        .sourceAggregateId(outbox.getSourceAggregateId())
        .eventType(outbox.getEventType())
        .category(outbox.getCategory())
        .status(NotificationStatus.PENDING)
        .severity(outbox.getSeverity())
        .audienceType(outbox.getAudienceType())
        .senderAudienceType(outbox.getSenderAudienceType())
        .channel(outbox.getChannel())
        .targetKey(outbox.getTargetKey())
        .senderKey(outbox.getSenderKey())
        .channelTarget(outbox.getChannelTarget())
        .templateCode(outbox.getTemplateCode())
        .title(outbox.getTitle())
        .message(outbox.getMessage())
        .dedupeKey(outbox.getDedupeKey())
        .metadataJson(outbox.getMetadataJson())
        .payloadJson(outbox.getPayloadJson())
        .occurredAt(outbox.getOccurredAt() == null ? now : outbox.getOccurredAt())
        .scheduledAt(outbox.getScheduledAt())
        .createdAt(now)
        .updatedAt(now)
        .isRead(false)
        .isDeleted(false)
        .ver(1L)
        .sub(outbox.getTargetKey())
        .build();
  }

  private void deliverNotification(String notificationId, Instant now) {
    Notification current = get(notificationId);
    if (current == null
        || current.isDeleted()
        || current.getStatus() == null
        || current.getStatus().isFinalStatus()) {
      return;
    }

    if (current.getStatus() == NotificationStatus.PENDING) {
      adapter.tryMarkProcessing(notificationId, now);
    }
    adapter.markDeliveredIfProcessing(notificationId, now);
  }

  private Notification get(String notificationId) {
    return adapter.getById(notificationId).orElse(null);
  }

  private void markRead(String notificationId) {
    Notification current = get(notificationId);
    if (current == null || current.isDeleted() || current.isRead() || current.getReadAt() != null) {
      return;
    }

    adapter.markReadIfUnread(notificationId, Instant.now(clock));
  }

  private void handleSoftDelete(String notificationId) {
    Notification current = get(notificationId);
    if (current == null || !current.isDeleted()) {
      return;
    }
    if (current.getStatus() == null || current.getStatus().isFinalStatus()) {
      return;
    }

    adapter.markCancelledIfDeleted(notificationId, Instant.now(clock));
  }
}
