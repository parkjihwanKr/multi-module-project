package com.memecommerce.product.port.service;

import com.memecommerce.product.port.usecase.event.PublishProductDraftCreatedToQueueCommand;

public interface ProductDraftEventProcessorServiceV1 {
  void publishToQueue(PublishProductDraftCreatedToQueueCommand command);
}
