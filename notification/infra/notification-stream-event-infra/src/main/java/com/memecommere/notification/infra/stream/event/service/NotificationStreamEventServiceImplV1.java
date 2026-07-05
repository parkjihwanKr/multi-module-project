package com.memecommere.notification.infra.stream.event.service;

import com.memecommerce.notification.port.stream.event.service.NotificationStreamEventServiceV1;
import com.memecommerce.notification.port.stream.event.usecase.command.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notification.port.stream.event.usecase.message.NotificationOutboxQueueMessage;
import com.memecommerce.notification.port.stream.event.usecase.type.NotificationOutboxActionType;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.sqs.SqsPublishTargets;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationStreamEventServiceImplV1 implements NotificationStreamEventServiceV1 {
  private final SqsEventPublisher sqsEventPublisher;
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
}
