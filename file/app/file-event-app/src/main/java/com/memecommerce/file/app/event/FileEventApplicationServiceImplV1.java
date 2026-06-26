package com.memecommerce.file.app.event;

import com.memecommerce.file.contract.app.FileEventApplicationServiceV1;
import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.contract.request.FileOutboxStreamRecord;
import com.memecommerce.file.contract.request.PublishFileOutboxToQueueRequest;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.usecase.command.FileOutboxQueueMessageCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand.PublishFileOutboxStreamRecordCommand;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileEventApplicationServiceImplV1 implements FileEventApplicationServiceV1 {

  private final FileOutboxProcessorServiceV1 fileOutboxProcessorService;

  @Override
  public void publishCleanupOutbox(PublishFileOutboxToQueueRequest request) {
    List<PublishFileOutboxStreamRecordCommand> records = request.records().stream()
        .map(this::toCommand)
        .toList();

    fileOutboxProcessorService.publishToQueue(
        PublishFileOutboxToQueueCommand.ofList(records));
  }

  @Override
  public void consumeCleanupOutbox(FileOutboxQueueMessage message) {
    fileOutboxProcessorService.consume(
        FileOutboxQueueMessageCommand.of(
            message.getOutboxId(), message.getFileId(), message.getPayload()));
  }

  private PublishFileOutboxStreamRecordCommand toCommand(FileOutboxStreamRecord record) {
    return PublishFileOutboxStreamRecordCommand.of(
        record.id(),
        record.fileId(),
        record.type(),
        record.status(),
        record.payload(),
        record.createdAt()
    );
  }
}