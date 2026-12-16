package com.memecommerce.product.port.consumer.event.service;

public interface ProductConsumerEventServiceV1 {
  boolean tryMarkProcessing(String outboxId);

  void markDone(String outboxId);

  void markFailed(String outboxId, String errorMessage);
}
