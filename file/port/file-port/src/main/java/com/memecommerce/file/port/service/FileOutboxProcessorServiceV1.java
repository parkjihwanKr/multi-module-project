package com.memecommerce.file.port.service;

public interface FileOutboxProcessorServiceV1 {
  // void stream(/*DynamodbEvent event*/);
  void consume();
}
