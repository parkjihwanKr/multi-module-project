package com.memecommerce.file.infra.event.service;

import com.memecommerce.file.infra.command.FileCleanupCommand;
import com.memecommerce.file.infra.outbox.entity.FileOutbox;
import com.memecommerce.file.infra.outbox.entity.FileOutboxEventType;
import com.memecommerce.file.infra.outbox.entity.FileOutboxReason;
import com.memecommerce.file.infra.outbox.entity.FileOutboxStatus;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.infra.event.role.RoleProofFileEventService;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.usecase.command.FileOutboxQueueMessageCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand.PublishFileOutboxStreamRecordCommand;
import com.memecommerce.file.port.event.usecase.command.ReplaceRoleProofFilesEventCommand;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboxProcessorServiceImplV1 implements FileOutboxProcessorServiceV1 {

  private static final long MAX_OUTBOX_ATTEMPTS = 5L;

  private final FileOutboxRepositoryImplV1 outboxRepository;
  private final FileRepositoryImplV1 repository;
  private final SqsEventPublisher sqsPublisher;
  private final String queueUrl;
  private final S3ObjectStorage objectStorage;
  private final String privateBucket;
  private final String publicBucket;
  private final RoleProofFileEventService roleProofFileEventService;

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
      cleanupS3Objects(current.getExpectedObjectKeys());
      outboxRepository.markDoneIfProcessing(outboxId);
    } catch (Exception e) {
      failCleanupOutbox(current, e, now);
      throw e;
    }
  }

  @Override
  public void replaceRoleProofFiles(ReplaceRoleProofFilesEventCommand command) {
    roleProofFileEventService.replace(command);
  }

  @Override
  public Optional<FileOutboxWorkflowResult> claimWorkflow(String outboxId) {
    if (outboxId == null || outboxId.isBlank()) return Optional.empty();
    if (!outboxRepository.markProcessingIfClaimable(outboxId)) return Optional.empty();
    return outboxRepository.getOrEmpty(outboxId).map(this::toWorkflowResult);
  }

  @Override
  public void requireExpectedObjectsUploaded(FileOutboxWorkflowResult outbox) {
    if (outbox == null) {
      throw new IllegalArgumentException("file outbox is required");
    }

    List<String> expectedObjectKeys = outbox.getExpectedObjectKeys() == null
        ? List.of()
        : outbox.getExpectedObjectKeys();
    List<String> missingKeys = expectedObjectKeys.stream()
        .filter(key -> key != null && !key.isBlank())
        .filter(key -> !objectStorage.exists(bucketFor(key), key))
        .toList();

    if (!missingKeys.isEmpty()) {
      throw new IllegalStateException("S3 업로드 완료 대기 중입니다. missingKeys=" + missingKeys);
    }
  }

  @Override
  public void completeWorkflow(String outboxId) {
    if (outboxId == null || outboxId.isBlank()) return;
    outboxRepository.markDoneIfProcessing(outboxId);
  }

  @Override
  public void failWorkflow(FileOutboxWorkflowResult outbox, Exception exception) {
    if (outbox == null || outbox.getId() == null || outbox.getId().isBlank()) return;

    long nextAttempts = Math.max(0L, outbox.getAttempts()) + 1L;
    if (nextAttempts < MAX_OUTBOX_ATTEMPTS) {
      outboxRepository.markFailedIfProcessing(outbox.getId(), nextAttempts, safeMessage(exception));
      return;
    }

    if (!outboxRepository.markTerminalFailedIfProcessing(outbox.getId())) return;

    // 최대 재시도 초과 시 별도 cleanup outbox를 생성해 S3 정리를 재시도 가능하게 남긴다.
    outboxRepository.put(
        FileOutbox.builder()
            .id(UUID.randomUUID().toString())
            .eventType(FileOutboxEventType.FILE_CLEANUP_REQUESTED)
            .status(FileOutboxStatus.PENDING)
            .userSub(outbox.getUserSub())
            .expectedObjectKeys(outbox.getExpectedObjectKeys())
            .targets(List.of())
            .reason(FileOutboxReason.PRODUCT_CREATE_FAILED)
            .createdAt(Instant.now())
            .attempts(0L)
            .build());
  }


  private static String safeMessage(Exception e) {
    String message = (e == null ? "" : e.getMessage());
    if (message == null) message = "";
    return message.length() > 500 ? message.substring(0, 500) : message;
  }

  private void failCleanupOutbox(
      GetFileOutboxResult outbox, Exception exception, Instant now) {
    long nextAttempts = Math.max(0L, outbox.getAttempts()) + 1L;
    if (nextAttempts >= MAX_OUTBOX_ATTEMPTS) {
      outboxRepository.markTerminalFailedIfProcessing(outbox.getId());
      return;
    }

    outboxRepository.markFailedIfProcessing(outbox.getId(), nextAttempts, safeMessage(exception));
  }

  private void cleanupS3Objects(List<String> keys) {
    if (keys == null || keys.isEmpty()) return;

    List<String> publicKeys = keys.stream()
        .filter(key -> key != null && key.startsWith("public/"))
        .toList();
    List<String> privateKeys = keys.stream()
        .filter(key -> key != null && !key.startsWith("public/"))
        .toList();

    if (!publicKeys.isEmpty()) objectStorage.deleteAll(publicBucket, publicKeys);
    if (!privateKeys.isEmpty()) objectStorage.deleteAll(privateBucket, privateKeys);
  }

  private String bucketFor(String key) {
    return key.startsWith("public/") ? publicBucket : privateBucket;
  }

  private FileOutboxWorkflowResult toWorkflowResult(GetFileOutboxResult outbox) {
    return FileOutboxWorkflowResult.builder()
        .id(outbox.getId())
        .userSub(outbox.getUserSub())
        .expectedObjectKeys(outbox.getExpectedObjectKeys())
        .attempts(outbox.getAttempts())
        .build();
  }
}
