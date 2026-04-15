package com.memecommerce.file.port.service;

import com.memecommerce.file.port.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.usecase.sqs.event.FileOutboxQueueMessage;

public interface FileOutboxProcessorServiceV1 {
  void publishToQueue(PublishFileOutboxToQueueCommand command);
  void consume(FileOutboxQueueMessage message);
}
