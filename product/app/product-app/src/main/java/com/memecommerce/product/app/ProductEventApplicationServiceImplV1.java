package com.memecommerce.product.app;

import com.memecommerce.product.port.service.ProductDraftEventProcessorServiceV1;
import com.memecommerce.product.port.service.ProductEventApplicationServiceV1;
import com.memecommerce.product.port.usecase.event.PublishProductDraftCreatedToQueueCommand;
import com.memecommerce.product.port.usecase.sqs.event.ProductDraftCreatedQueueMessage;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductEventApplicationServiceImplV1 implements ProductEventApplicationServiceV1 {

  private final ProductDraftEventProcessorServiceV1 productDraftEventProcessorService;

  @Override
  public void publishDraftCreated(PublishProductDraftCreatedToQueueCommand command) {
    productDraftEventProcessorService.publishToQueue(command);
  }

  @Override
  public void consumeDraftCreated(ProductDraftCreatedQueueMessage message) {
    productDraftEventProcessorService.consume(message);
  }
}
