package com.memecommerce.product.infra.stream.event;

import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.sqs.SqsGroupIdPrefix;
import com.memecommerce.platform.aws.sqs.SqsPublishTargets;
import com.memecommerce.product.port.stream.event.service.ProductStreamEventServiceV1;
import com.memecommerce.product.port.stream.event.usecase.command.ProductStreamEventQueueMessage;
import com.memecommerce.product.port.stream.event.usecase.command.PublishProductStreamEventToQueueCommand;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductStreamEventServiceImplV1 implements ProductStreamEventServiceV1 {
  private final SqsEventPublisher sqsEventPublisher;
  private final String queueUrl;

  @Override
  public void publishToQueue(PublishProductStreamEventToQueueCommand command) {
    if (command == null || command.getMessages().isEmpty()) return;

    for (ProductStreamEventQueueMessage message : command.getMessages()) {
      if (message == null || isBlank(message.productId())) continue;

      sqsEventPublisher.publish(
          queueUrl,
          message,
          SqsPublishTargets.group(SqsGroupIdPrefix.PRODUCT_OUTBOX, message.productId()),
          SqsPublishTargets.dedup(message.outboxId()));
    }
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
