package com.memecommerce.file.infra.event.service;

import com.memecommerce.file.infra.command.FileCleanupCommand;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.usecase.command.FileOutboxQueueMessageCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand.PublishFileOutboxStreamRecordCommand;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboxProcessorServiceImplV1 implements FileOutboxProcessorServiceV1 {

  private final FileOutboxRepositoryImplV1 outboxRepository;
  private final FileRepositoryImplV1 repository;
  private final SqsEventPublisher sqsPublisher;
  private final String queueUrl;

  @Override
  public void publishToQueue(PublishFileOutboxToQueueCommand command) {
    if (command == null || command.getRecords() == null || command.getRecords().isEmpty()) return;

    for (PublishFileOutboxStreamRecordCommand record : command.getRecords()) {
      if (record == null || record.getId() == null || record.getId().isBlank()) continue;
      FileOutboxQueueMessageCommand queueMessageCommand =
          FileOutboxQueueMessageCommand.from(record);
      sqsPublisher.publish(queueUrl, queueMessageCommand);
    }
  }

  @Override
  public void consume(FileOutboxQueueMessageCommand command) {
    if (command == null || command.getOutboxId() == null || command.getOutboxId().isBlank()) return;

    String outboxId = command.getOutboxId();
    if (!outboxRepository.markProcessingIfClaimable(outboxId)) return;

    Optional<GetFileOutboxResult> currentOpt = outboxRepository.getOrEmpty(outboxId);
    if (currentOpt.isEmpty()) return;

    GetFileOutboxResult current = currentOpt.get();
    Instant now = Instant.now();

    try {
      repository.cleanup(FileCleanupCommand.of(
          current.getUserSub(), current.getTargets()));
      outboxRepository.markDoneIfProcessing(outboxId);
    } catch (Exception e) {
      long nextAttempts = Math.max(0L, current.getAttempts()) + 1L;
      Instant nextRetryAt = now.plusSeconds(Math.min(3600, 10L * nextAttempts));
      outboxRepository.markFailedAndBackoffIfProcessing(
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
