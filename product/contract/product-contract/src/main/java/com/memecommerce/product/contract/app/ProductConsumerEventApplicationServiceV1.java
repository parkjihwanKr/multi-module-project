package com.memecommerce.product.contract.app;

import com.memecommerce.product.contract.event.ProductConsumerEventQueueMessage;

public interface ProductConsumerEventApplicationServiceV1 {
  void consume(ProductConsumerEventQueueMessage message);
}
