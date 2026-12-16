package com.memecommerce.user.infra.stream.event.service;

import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.sqs.SqsGroupIdPrefix;
import com.memecommerce.platform.aws.sqs.SqsPublishTargets;
import com.memecommerce.user.port.stream.event.service.UserStreamEventServiceV1;
import com.memecommerce.user.port.stream.event.usecase.command.PublishUserStreamEventToQueueCommand;
import com.memecommerce.user.port.stream.event.usecase.message.UserStreamEventQueueMessage;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserStreamEventServiceImplV1 implements UserStreamEventServiceV1 {
  private final SqsEventPublisher sqsEventPublisher;
  private final String queueUrl;

  @Override
  public void publishToQueue(PublishUserStreamEventToQueueCommand command) {
    if (command == null || command.getMessages().isEmpty()) return;

    for (UserStreamEventQueueMessage message : command.getMessages()) {
      if (message == null || isBlank(message.userId())) continue;

      sqsEventPublisher.publish(
          queueUrl,
          message,
          SqsPublishTargets.group(SqsGroupIdPrefix.USER_OUTBOX, message.userId()),
          SqsPublishTargets.dedup(message.outboxId()));
    }
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
