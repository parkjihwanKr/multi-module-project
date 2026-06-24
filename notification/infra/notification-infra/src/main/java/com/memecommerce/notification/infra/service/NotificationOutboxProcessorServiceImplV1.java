package com.memecommerce.notification.infra.service;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationStatus;
import com.memecommerce.notification.port.repository.NotificationQueryRepositoryV1;
import com.memecommerce.notification.port.repository.NotificationTransactionRepositoryV1;
import com.memecommerce.notification.port.service.NotificationOutboxProcessorServiceV1;
import com.memecommerce.notification.port.usecase.outbox.NotificationOutboxActionType;
import com.memecommerce.notification.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notification.port.usecase.sqs.event.NotificationOutboxQueueMessage;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.core.sqs.SqsPublishTargets;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationOutboxProcessorServiceImplV1 implements NotificationOutboxProcessorServiceV1 {

  private final NotificationQueryRepositoryV1 notificationQueryRepository;
  private final NotificationTransactionRepositoryV1 notificationTransactionRepository;
  private final SqsEventPublisher sqsEventPublisher;
  private final Clock clock;
  private final String queueUrl;

  @Override
  public void publishToQueue(PublishNotificationOutboxToQueueCommand command) {
    if (command == null || command.getNotificationIds().isEmpty()) return;

    for (String notificationId : command.getNotificationIds()) {
      if (notificationId == null || notificationId.isBlank()) continue;
      NotificationOutboxActionType actionType = command.getActionType();
      NotificationOutboxQueueMessage message =
          NotificationOutboxQueueMessage.of(notificationId, actionType);
      sqsEventPublisher.publish(
          queueUrl,
          message,
          SqsPublishTargets.group(actionType.name(), notificationId),
          SqsPublishTargets.dedup(notificationId + "#" + actionType.name()));
    }
  }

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

    String notificationId = message.notificationId();
    Notification current = get(notificationId);
    if (current == null
        || current.isDeleted()
        || current.getStatus() == null
        || current.getStatus().isFinalStatus()) {
      return;
    }

    try {
      if (!moveToProcessingIfNeeded(current)) {
        Notification latest = get(notificationId);
        if (latest == null
            || latest.isDeleted()
            || latest.getStatus() == null
            || latest.getStatus().isFinalStatus()
            || latest.getStatus() != NotificationStatus.PROCESSING) {
          return;
        }
      }

      Notification processing = get(notificationId);
      if (processing == null || processing.getStatus() != NotificationStatus.PROCESSING) {
        return;
      }

      if (processing.getChannel() != NotificationChannel.IN_APP) {
        markFailedIfPossible(notificationId);
        return;
      }

      markDelivered(processing);
    } catch (Exception e) {
      markFailedIfPossible(notificationId);
      throw e;
    }
  }

  private Notification get(String notificationId) {
    return notificationQueryRepository.getById(notificationId).orElse(null);
  }

  private boolean moveToProcessingIfNeeded(Notification current) {
    if (current.getStatus() == NotificationStatus.PROCESSING) return true;
    if (current.getStatus() != NotificationStatus.PENDING) return false;

    Instant now = Instant.now(clock);
    return notificationTransactionRepository.tryMarkProcessing(current.getId(), now);
  }

  private void markDelivered(Notification current) {
    Instant now = Instant.now(clock);
    notificationTransactionRepository.markDeliveredIfProcessing(current.getId(), now);
  }

  private void markFailedIfPossible(String notificationId) {
    Notification latest = get(notificationId);
    if (latest == null || latest.getStatus() == null || latest.getStatus().isFinalStatus()) {
      return;
    }

    Instant now = Instant.now(clock);
    notificationTransactionRepository.markFailedIfProcessing(notificationId, now);
  }

  private void markRead(String notificationId) {
    Notification current = get(notificationId);
    if (current == null || current.isDeleted() || current.getReadAt() != null) {
      return;
    }

    Instant now = Instant.now(clock);
    notificationTransactionRepository.markReadIfUnread(notificationId, now);
  }

  private void handleSoftDelete(String notificationId) {
    Notification current = get(notificationId);
    if (current == null || !current.isDeleted()) {
      return;
    }
    if (current.getStatus() == null || current.getStatus().isFinalStatus()) {
      return;
    }

    Instant now = Instant.now(clock);
    notificationTransactionRepository.markCancelledIfDeleted(notificationId, now);
  }
}
