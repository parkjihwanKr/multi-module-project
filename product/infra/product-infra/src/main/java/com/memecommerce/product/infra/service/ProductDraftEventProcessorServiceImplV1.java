package com.memecommerce.product.infra.service;

import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
import com.memecommerce.product.port.service.ProductDraftEventProcessorServiceV1;
import com.memecommerce.product.port.usecase.event.PublishProductDraftCreatedToQueueCommand;
import com.memecommerce.product.port.usecase.sqs.event.ProductDraftCreatedQueueMessage;
import java.util.Objects;

public class ProductDraftEventProcessorServiceImplV1 implements ProductDraftEventProcessorServiceV1 {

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

    for (ProductDraftCreatedQueueMessage message : command.getMessages()) {
      if (message == null || isBlank(message.productId())) continue;

      sqsEventPublisher.publish(
          queueUrl,
          message,
          message.productId(),
          "product-draft-created:" + message.productId());
    }
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
