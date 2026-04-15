package com.memecommerce.file.port.usecase.sqs.event;

public record FileOutboxQueueMessage(String outboxId) {
  public static FileOutboxQueueMessage of(String outboxId) {
    return new FileOutboxQueueMessage(outboxId);
  }
}
