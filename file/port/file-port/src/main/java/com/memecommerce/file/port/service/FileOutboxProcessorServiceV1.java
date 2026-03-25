package com.memecommerce.file.port.service;

import com.memecommerce.file.port.usecase.command.PublishFileOutboxToQueueCommand;

public interface FileOutboxProcessorServiceV1 {
  void stream(PublishFileOutboxToQueueCommand command);
  void consume();
}
