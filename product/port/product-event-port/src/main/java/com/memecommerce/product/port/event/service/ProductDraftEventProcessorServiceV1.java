package com.memecommerce.product.port.event.service;

import com.memecommerce.product.port.event.usecase.command.PublishProductDraftCreatedToQueueCommand;

public interface ProductDraftEventProcessorServiceV1 {
  void publishToQueue(PublishProductDraftCreatedToQueueCommand command);
}
