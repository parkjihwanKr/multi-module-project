package com.memecommerce.product.infra.service;

import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notifcation.port.usecase.command.SendProductDraftCommand;
import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
import com.memecommerce.product.port.service.ProductDraftEventProcessorServiceV1;
import com.memecommerce.product.port.usecase.event.PublishProductDraftCreatedToQueueCommand;
import com.memecommerce.product.port.usecase.sqs.event.ProductDraftCreatedQueueMessage;
import java.util.Objects;

public class ProductDraftEventProcessorServiceImplV1 implements ProductDraftEventProcessorServiceV1 {

  private final SqsEventPublisher sqsEventPublisher;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;
  private final String queueUrl;

  public ProductDraftEventProcessorServiceImplV1(
      SqsEventPublisher sqsEventPublisher,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      String queueUrl) {
    this.sqsEventPublisher = Objects.requireNonNull(sqsEventPublisher);
    this.notificationCommandOutboundPort = Objects.requireNonNull(notificationCommandOutboundPort);
    this.queueUrl = Objects.requireNonNull(queueUrl).trim();
  }

  @Override
  public void publishToQueue(PublishProductDraftCreatedToQueueCommand command) {
    if (command == null || command.getMessages().isEmpty()) return;

    for (ProductDraftCreatedQueueMessage message : command.getMessages()) {
      if (message == null || isBlank(message.productId())) continue;

      sqsEventPublisher.publish(
          queueUrl,
          message,
          message.productId(),
          "product-draft-created:" + message.productId());
    }
  }

  @Override
  public void consume(ProductDraftCreatedQueueMessage message) {
    if (message == null
        || isBlank(message.productId())
        || isBlank(message.userSub())
        || isBlank(message.productName())
        || isBlank(message.ownerNickname())) {
      return;
    }

    notificationCommandOutboundPort.sendProductDraft(
        SendProductDraftCommand.of(
            message.userSub(), message.productId(), message.productName(), message.ownerNickname()));
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
