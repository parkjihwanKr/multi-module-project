package com.memecommerce.product.port.service;

import com.memecommerce.product.port.usecase.event.PublishProductDraftCreatedToQueueCommand;
import com.memecommerce.product.port.usecase.sqs.event.ProductDraftCreatedQueueMessage;

public interface ProductDraftEventProcessorServiceV1 {
  void publishToQueue(PublishProductDraftCreatedToQueueCommand command);
  void consume(ProductDraftCreatedQueueMessage message);
}
