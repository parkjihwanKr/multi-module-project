package com.memecommerce.file.infra.service;

import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.service.FileServiceV1;
import com.memecommerce.file.port.usecase.command.FileOutboxStreamRecord;
import com.memecommerce.file.port.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import com.memecommerce.file.port.usecase.sqs.event.FileOutboxQueueMessage;
import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboxProcessorServiceImplV1 implements FileOutboxProcessorServiceV1 {

  private final FileCleanupOutboxRepositoryV1 outboxRepo;
  private final FileServiceV1 fileService;
  private final SqsEventPublisher sqsPublisher;
  private final String queueUrl;

  @Override
  public void publishToQueue(PublishFileOutboxToQueueCommand command) {
    if (command == null || command.records() == null || command.records().isEmpty()) return;

    for (FileOutboxStreamRecord record : command.records()) {
      if (record == null || record.id() == null || record.id().isBlank()) continue;
      sqsPublisher.publish(queueUrl, FileOutboxQueueMessage.of(record.id()));
    }
  }

  @Override
  public void consume(FileOutboxQueueMessage message) {
    if (message == null || message.outboxId() == null || message.outboxId().isBlank()) return;

    String outboxId = message.outboxId();
    if (!outboxRepo.markProcessingIfClaimable(outboxId)) return;

    Optional<GetFileOutboxResult> currentOpt = outboxRepo.getOrEmpty(outboxId);
    if (currentOpt.isEmpty()) return;

    GetFileOutboxResult current = currentOpt.get();
    Instant now = Instant.now();

    try {
      fileService.deleteProductFiles(
          current.getUserSub(),
          current.getPkList(),
          current.getSkList()
      );
      outboxRepo.markDoneIfProcessing(outboxId);
    } catch (Exception e) {
      long nextAttempts = Math.max(0L, current.getAttempts()) + 1L;
      Instant nextRetryAt = now.plusSeconds(Math.min(3600, 10L * nextAttempts));
      outboxRepo.markFailedAndBackoffIfProcessing(
          outboxId,
          nextAttempts,
          nextRetryAt,
          safeMessage(e)
      );
      throw e;
    }
  }

  private static String safeMessage(Exception e) {
    String message = (e == null ? "" : e.getMessage());
    if (message == null) message = "";
    return message.length() > 500 ? message.substring(0, 500) : message;
  }
}
