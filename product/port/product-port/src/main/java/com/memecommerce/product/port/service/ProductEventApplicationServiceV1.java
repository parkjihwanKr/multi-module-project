package com.memecommerce.product.port.service;

import com.memecommerce.product.port.usecase.event.PublishProductDraftCreatedToQueueCommand;
import com.memecommerce.product.port.usecase.sqs.event.ProductDraftCreatedQueueMessage;

public interface ProductEventApplicationServiceV1 {
  void publishDraftCreated(PublishProductDraftCreatedToQueueCommand command);
  void consumeDraftCreated(ProductDraftCreatedQueueMessage message);
}
