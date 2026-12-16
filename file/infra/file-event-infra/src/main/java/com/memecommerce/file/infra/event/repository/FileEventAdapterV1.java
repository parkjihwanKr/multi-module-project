package com.memecommerce.file.infra.event.repository;

import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.infra.command.FileCleanupCommand;
import com.memecommerce.file.infra.ddb.mapper.FileItemMapper;
import com.memecommerce.file.infra.outbox.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.infra.outbox.entity.FileOutbox;
import com.memecommerce.file.infra.outbox.entity.FileOutboxEventType;
import com.memecommerce.file.infra.outbox.entity.FileOutboxReason;
import com.memecommerce.file.infra.outbox.entity.FileOutboxStatus;
import com.memecommerce.file.infra.outbox.entity.FileOutboxTarget;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.infra.repository.FileRepositoryImplV1;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutRequest;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

public final class FileEventAdapterV1 {
  private final DynamoDbClient dynamoDb;
  private final String fileTableName;
  private final FileRepositoryImplV1 fileRepository;
  private final FileOutboxRepositoryImplV1 outboxRepository;

  public FileEventAdapterV1(
      DynamoDbClient dynamoDb,
      String fileTableName,
      FileRepositoryImplV1 fileRepository,
      FileOutboxRepositoryImplV1 outboxRepository) {
    this.dynamoDb = dynamoDb;
    this.fileTableName = fileTableName;
    this.fileRepository = fileRepository;
    this.outboxRepository = outboxRepository;
  }

  public void putFiles(List<UploadFile> files) {
    if (files == null || files.isEmpty()) return;
    List<WriteRequest> writes =
        files.stream()
            .map(
                file ->
                    WriteRequest.builder()
                        .putRequest(PutRequest.builder().item(FileItemMapper.toItem(file)).build())
                        .build())
            .toList();
    Map<String, List<WriteRequest>> remaining = Map.of(fileTableName, writes);
    for (int attempt = 0; attempt < 4; attempt++) {
      remaining =
          dynamoDb
              .batchWriteItem(BatchWriteItemRequest.builder().requestItems(remaining).build())
              .unprocessedItems();
      if (remaining == null || remaining.isEmpty()) return;
    }
    throw FileCustomException.operationFailed("파일 메타데이터 일부를 저장하지 못했습니다.");
  }

  public void putProductDraftFiles(List<UploadFile> files) {
    for (UploadFile file : files) {
      dynamoDb.putItem(
          PutItemRequest.builder()
              .tableName(fileTableName)
              .item(FileItemMapper.toItem(file))
              .build());
    }
  }

  public static String productDraftFileId(String key) {
    return "product-upload#" + UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
  }

  public boolean claimOutbox(String outboxId) {
    return outboxRepository.markProcessingIfClaimable(outboxId);
  }

  public Optional<GetFileOutboxResult> getOutbox(String outboxId) {
    return outboxRepository.getOrEmpty(outboxId);
  }

  public void cleanupFileMetadata(GetFileOutboxResult outbox) {
    fileRepository.cleanup(FileCleanupCommand.of(outbox.getUserSub(), outbox.getTargets()));
  }

  public void cleanupProductFileMetadata(GetFileOutboxResult outbox, List<String> objectKeys) {
    var allowedIds =
        objectKeys.stream()
            .map(FileEventAdapterV1::productDraftFileId)
            .collect(java.util.stream.Collectors.toSet());
    var targets =
        outbox.getTargets() == null
            ? List.<GetFileOutboxResult.Target>of()
            : outbox.getTargets().stream()
                .filter(target -> allowedIds.contains(target.getSk()))
                .toList();
    fileRepository.cleanup(FileCleanupCommand.of(outbox.getUserSub(), targets));
  }

  public void completeOutbox(String outboxId) {
    outboxRepository.markDoneIfProcessing(outboxId);
  }

  public void failOutbox(String outboxId, long attempts, String message) {
    outboxRepository.markFailedIfProcessing(outboxId, attempts, message);
  }

  public boolean terminalFailOutbox(String outboxId) {
    return outboxRepository.markTerminalFailedIfProcessing(outboxId);
  }

  public void createCleanupOutbox(String userSub, List<FileOutboxTarget> targets, Instant now) {
    outboxRepository.put(CreateFileCleanupOutboxCommand.of(userSub, targets, now));
  }

  public void createEmojiCleanupOutbox(
      String userSub, List<String> pkList, List<String> skList, Instant now) {
    if (pkList == null || skList == null || pkList.size() != skList.size()) {
      throw FileCustomException.invalidArgument("이모지 파일 정리 대상이 올바르지 않습니다.");
    }
    List<FileOutboxTarget> targets = new java.util.ArrayList<>(pkList.size());
    for (int index = 0; index < pkList.size(); index++) {
      targets.add(FileOutboxTarget.builder().pk(pkList.get(index)).sk(skList.get(index)).build());
    }
    createCleanupOutbox(userSub, targets, now);
  }

  public void createTerminalFailureCleanupOutbox(
      String userSub, List<String> expectedObjectKeys, Instant now) {
    List<FileOutboxTarget> targets =
        expectedObjectKeys == null
            ? List.of()
            : expectedObjectKeys.stream()
                .filter(
                    key ->
                        key != null
                            && (key.contains("/products/")
                                || key.startsWith("private/certs/users/")))
                .map(key -> FileOutboxTarget.of(userSub, productDraftFileId(key)))
                .toList();
    outboxRepository.put(
        FileOutbox.builder()
            .id(UUID.randomUUID().toString())
            .eventType(FileOutboxEventType.FILE_CLEANUP_REQUESTED)
            .status(FileOutboxStatus.PENDING)
            .userSub(userSub)
            .expectedObjectKeys(expectedObjectKeys)
            .targets(targets)
            .reason(FileOutboxReason.PRODUCT_CREATE_FAILED)
            .createdAt(now)
            .attempts(0L)
            .build());
  }

  public void scheduleProductDraftCleanup(
      com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult source,
      Instant now) {
    List<String> keys =
        source.getExpectedObjectKeys() == null ? List.of() : source.getExpectedObjectKeys();
    var cleanup =
        FileOutbox.builder()
            .id("PRODUCT_CLEANUP#" + source.getId())
            .eventType(FileOutboxEventType.PRODUCT_DRAFT_CLEANUP)
            .workflowPayload(source.getWorkflowPayload())
            .status(FileOutboxStatus.PENDING)
            .userSub(source.getUserSub())
            .expectedObjectKeys(keys)
            .targets(
                keys.stream()
                    .filter(key -> key != null && !key.isBlank())
                    .distinct()
                    .map(key -> FileOutboxTarget.of(source.getUserSub(), productDraftFileId(key)))
                    .toList())
            .reason(FileOutboxReason.PRODUCT_CREATE_FAILED)
            .createdAt(now)
            .attempts(0L)
            .build();
    outboxRepository.markTerminalAndCreateCleanup(source.getId(), cleanup);
  }
}
