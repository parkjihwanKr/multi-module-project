package com.memecommerce.product.infra.event.service;

import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.product.port.event.service.ProductDraftEventProcessorServiceV1;
import com.memecommerce.product.port.event.usecase.command.PublishProductDraftCreatedToQueueCommand;
import com.memecommerce.product.port.event.usecase.message.ProductDraftCreatedSqsMessage;
import java.util.Objects;

public class ProductDraftEventProcessorServiceImplV1
    implements ProductDraftEventProcessorServiceV1 {

  private final SqsEventPublisher sqsEventPublisher;
  private final String queueUrl;

  public ProductDraftEventProcessorServiceImplV1(
      SqsEventPublisher sqsEventPublisher, String queueUrl) {
    this.sqsEventPublisher = Objects.requireNonNull(sqsEventPublisher);
    this.queueUrl = Objects.requireNonNull(queueUrl).trim();
  }

  @Override
  public void publishToQueue(PublishProductDraftCreatedToQueueCommand command) {
    if (command == null || command.getMessages().isEmpty()) return;

    for (ProductDraftCreatedSqsMessage message : command.getMessages()) {
      if (message == null || isBlank(message.getProductId())) continue;

      sqsEventPublisher.publish(
          queueUrl,
          message,
          message.getProductId(),
          "product-draft-created:" + message.getProductId());
    }
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
