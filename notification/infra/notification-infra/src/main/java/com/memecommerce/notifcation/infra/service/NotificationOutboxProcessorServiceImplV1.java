package com.memecommerce.notifcation.infra.service;

import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.domain.entity.NotificationChannel;
import com.memecommerce.notifcation.domain.entity.NotificationStatus;
import com.memecommerce.notifcation.port.repository.NotificationQueryRepositoryV1;
import com.memecommerce.notifcation.port.repository.NotificationTransactionRepositoryV1;
import com.memecommerce.notifcation.port.service.NotificationOutboxProcessorServiceV1;
import com.memecommerce.notifcation.port.usecase.outbox.NotificationOutboxActionType;
import com.memecommerce.notifcation.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notifcation.port.usecase.sqs.event.NotificationOutboxQueueMessage;
import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public class NotificationOutboxProcessorServiceImplV1 implements NotificationOutboxProcessorServiceV1 {

  private final NotificationQueryRepositoryV1 notificationQueryRepository;
  private final NotificationTransactionRepositoryV1 notificationTransactionRepository;
  private final SqsEventPublisher sqsEventPublisher;
  private final Clock clock;
  private final String queueUrl;

  public NotificationOutboxProcessorServiceImplV1(
      NotificationQueryRepositoryV1 notificationQueryRepository,
      NotificationTransactionRepositoryV1 notificationTransactionRepository,
      SqsEventPublisher sqsEventPublisher,
      Clock clock,
      String queueUrl
  ) {
    this.notificationQueryRepository = Objects.requireNonNull(notificationQueryRepository);
    this.notificationTransactionRepository = Objects.requireNonNull(notificationTransactionRepository);
    this.sqsEventPublisher = Objects.requireNonNull(sqsEventPublisher);
    this.clock = Objects.requireNonNull(clock);
    this.queueUrl = Objects.requireNonNull(queueUrl).trim();
  }

  @Override
  public void publishToQueue(PublishNotificationOutboxToQueueCommand command) {
    if (command == null || command.getNotificationIds().isEmpty()) return;

    for (String notificationId : command.getNotificationIds()) {
      if (notificationId == null || notificationId.isBlank()) continue;
      sqsEventPublisher.publish(
          queueUrl,
          NotificationOutboxQueueMessage.of(notificationId, command.getActionType()));
    }
  }

  @Override
  public void consume(NotificationOutboxQueueMessage message) {
    if (message == null || message.notificationId() == null || message.notificationId().isBlank()) {
      return;
    }

    if (message.actionType() == NotificationOutboxActionType.MARK_READ) {
      markRead(message.notificationId());
      return;
    }

    if (message.actionType() == NotificationOutboxActionType.SOFT_DELETE) {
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
