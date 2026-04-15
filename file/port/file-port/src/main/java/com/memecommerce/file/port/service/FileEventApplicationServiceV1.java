package com.memecommerce.file.port.service;

import com.memecommerce.file.port.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.usecase.sqs.event.FileOutboxQueueMessage;

public interface FileEventApplicationServiceV1 {
  void publishCleanupOutbox(PublishFileOutboxToQueueCommand command);
  void consumeCleanupOutbox(FileOutboxQueueMessage message);
}
