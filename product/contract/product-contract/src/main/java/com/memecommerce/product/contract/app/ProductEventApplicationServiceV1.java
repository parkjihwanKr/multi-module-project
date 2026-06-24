package com.memecommerce.product.contract.app;

import com.memecommerce.product.contract.event.ProductDraftCreatedQueueMessage;
import com.memecommerce.product.contract.event.PublishProductDraftCreatedToQueueRequest;

public interface ProductEventApplicationServiceV1 {
  void publishDraftCreated(PublishProductDraftCreatedToQueueRequest command);
  void consumeDraftCreated(ProductDraftCreatedQueueMessage message);
}
