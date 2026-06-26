package com.memecommerce.file.port.event.service;

import com.memecommerce.file.port.event.usecase.command.FileOutboxQueueMessageCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand;

public interface FileOutboxProcessorServiceV1 {
  void publishToQueue(PublishFileOutboxToQueueCommand command);
  void consume(FileOutboxQueueMessageCommand command);
}
