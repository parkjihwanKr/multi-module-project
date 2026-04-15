package com.memecommerce.file.app.service;

import com.memecommerce.file.port.service.FileEventApplicationServiceV1;
import com.memecommerce.file.port.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.usecase.sqs.event.FileOutboxQueueMessage;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileEventApplicationServiceImplV1 implements FileEventApplicationServiceV1 {

  private final FileOutboxProcessorServiceV1 fileOutboxProcessorService;

  @Override
  public void publishCleanupOutbox(PublishFileOutboxToQueueCommand command) {
    fileOutboxProcessorService.publishToQueue(command);
  }

  @Override
  public void consumeCleanupOutbox(FileOutboxQueueMessage message) {
    fileOutboxProcessorService.consume(message);
  }
}
