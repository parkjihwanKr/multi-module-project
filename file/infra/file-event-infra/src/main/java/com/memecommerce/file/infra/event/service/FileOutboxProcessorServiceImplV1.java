package com.memecommerce.file.infra.event.service;

import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.policy.EmojiArchiveUpload;
import com.memecommerce.file.infra.event.repository.FileEventAdapterV1;
import com.memecommerce.file.infra.event.role.RoleProofFileEventService;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.usecase.command.CreateProductDraftFilesEventCommand;
import com.memecommerce.file.port.event.usecase.command.CreatePromotionImageFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.FileOutboxQueueMessageCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand.PublishFileOutboxStreamRecordCommand;
import com.memecommerce.file.port.event.usecase.command.ReplaceRoleProofFilesEventCommand;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.file.port.event.usecase.result.PromotionImageFileEventSnapshot;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import com.memecommerce.platform.aws.s3.S3ObjectStorage;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import java.time.Instant;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboxProcessorServiceImplV1 implements FileOutboxProcessorServiceV1 {

  private static final long MAX_OUTBOX_ATTEMPTS = 5L;

  private final FileEventAdapterV1 fileEventAdapter;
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
    if (!fileEventAdapter.claimOutbox(outboxId)) return;

    Optional<GetFileOutboxResult> currentOpt = fileEventAdapter.getOutbox(outboxId);
    if (currentOpt.isEmpty()) return;

    GetFileOutboxResult current = currentOpt.get();
    Instant now = Instant.now();

    try {
      fileEventAdapter.cleanupFileMetadata(current);
      cleanupS3Objects(current.getExpectedObjectKeys());
      fileEventAdapter.completeOutbox(outboxId);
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
  public PromotionImageFileEventSnapshot createPromotionImageFile(
      CreatePromotionImageFileEventCommand command) {
    if (command == null
        || command.userSub() == null
        || command.userSub().isBlank()
        || command.pubId() == null
        || command.pubId().isBlank()
        || command.fileKey() == null
        || command.fileKey().isBlank()
        || command.size() < 1) {
      throw FileCustomException.invalidArgument("프로모션 이미지 파일 정보가 올바르지 않습니다.");
    }
    Instant now = Instant.now();
    String fileId = "promotion-image#" + now + "#" + UUID.randomUUID();
    UploadFile file =
        UploadFile.builder()
            .userSub(command.userSub())
            .pubId(command.pubId())
            .fileId(fileId)
            .fileType(FileType.PROMOTION_IMAGE)
            .bucket(publicBucket)
            .key(command.fileKey())
            .contentType(command.contentType())
            .size(command.size())
            .createdAt(now)
            .nickname(command.nickname())
            .build();
    fileEventAdapter.putFiles(List.of(file));
    return new PromotionImageFileEventSnapshot(
        fileId, publicBucket, file.getKey(), file.getContentType(), file.getSize(), now);
  }

  @Override
  public void createProductDraftFiles(CreateProductDraftFilesEventCommand command) {
    if (command == null
        || command.userSub() == null
        || command.userSub().isBlank()
        || command.productId() == null
        || command.productId().isBlank()
        || command.files() == null
        || command.files().isEmpty()) {
      throw FileCustomException.invalidArgument("상품 초안 파일 정보가 올바르지 않습니다.");
    }
    Instant now = Instant.now();
    List<UploadFile> files =
        command.files().stream()
            .map(
                item -> {
                  if (item.key() == null || item.key().isBlank()) {
                    throw FileCustomException.invalidArgument("상품 초안 파일 key는 필수입니다.");
                  }
                  return UploadFile.builder()
                      .userSub(command.userSub())
                      .pubId(command.pubId())
                      .fileId(FileEventAdapterV1.productDraftFileId(item.key()))
                      .fileType(item.certificate() ? FileType.PRODUCT_CERT : FileType.PRODUCT_IMAGE)
                      .bucket(item.certificate() ? privateBucket : publicBucket)
                      .key(item.key())
                      .contentType(item.contentType())
                      .size(item.size())
                      .createdAt(now)
                      .nickname(command.nickname())
                      .productId(command.productId())
                      .build();
                })
            .toList();
    fileEventAdapter.putProductDraftFiles(files);
  }

  @Override
  public Optional<FileOutboxWorkflowResult> claimWorkflow(String outboxId) {
    if (outboxId == null || outboxId.isBlank()) return Optional.empty();
    if (!fileEventAdapter.claimOutbox(outboxId)) return Optional.empty();
    return fileEventAdapter.getOutbox(outboxId).map(this::toWorkflowResult);
  }

  @Override
  public void requireExpectedObjectsUploaded(FileOutboxWorkflowResult outbox) {
    if (outbox == null) {
      throw FileCustomException.invalidArgument("file outbox is required");
    }

    List<String> expectedObjectKeys =
        outbox.getExpectedObjectKeys() == null ? List.of() : outbox.getExpectedObjectKeys();
    List<String> missingKeys =
        expectedObjectKeys.stream()
            .filter(key -> key != null && !key.isBlank())
            .filter(key -> !objectStorage.exists(bucketFor(key), key))
            .toList();

    if (!missingKeys.isEmpty()) {
      throw FileCustomException.operationFailed("S3 업로드 완료 대기 중입니다. missingKeys=" + missingKeys);
    }
  }

  @Override
  public List<EmojiArchiveImage> unpackEmojiArchive(
      FileOutboxWorkflowResult outbox, String archiveKey, String coverKey) {
    List<String> keys = outbox.getExpectedObjectKeys();
    if (!EmojiArchiveUpload.isArchiveKey(archiveKey) || coverKey == null
        || !coverKey.startsWith("public/") || keys == null || keys.size() != 2
        || !keys.contains(archiveKey) || !keys.contains(coverKey)) {
      throw FileCustomException.invalidArgument("예약한 대표 이미지와 ZIP이 일치하지 않습니다.");
    }

    var archive = objectStorage.readBounded(privateBucket, archiveKey, EmojiArchiveUpload.MAX_BYTES);
    String imageType = "SUBMIT_MEME_EMOJI_PACK".equals(outbox.getEventType())
        ? FileConstant.MEME_EMOJI_IMAGE : FileConstant.EMOJI_DRAFT_IMAGE;
    var images = EmojiArchiveReader.read(archive, imageType);
    List<EmojiArchiveImage> result = new ArrayList<>(images.size());
    for (int i = 0; i < images.size(); i++) {
      var image = images.get(i);
      String key = EmojiArchiveUpload.imageKey(coverKey, i + 1);
      objectStorage.put(publicBucket, key, image.contentType(), image.bytes());
      result.add(new EmojiArchiveImage(key, image.name(), image.contentType(), image.bytes().length));
    }
    return List.copyOf(result);
  }

  @Override
  public void completeWorkflow(String outboxId) {
    if (outboxId == null || outboxId.isBlank()) return;
    fileEventAdapter.completeOutbox(outboxId);
  }

  @Override
  public void failWorkflow(FileOutboxWorkflowResult outbox, Exception exception) {
    if (outbox == null || outbox.getId() == null || outbox.getId().isBlank()) return;

    long nextAttempts = Math.max(0L, outbox.getAttempts()) + 1L;
    if ("PRODUCT_DRAFT_CLEANUP".equals(outbox.getEventType())) {
      // 보상 실패는 정리 대상이 남아 있는 동안 계속 재시도할 수 있게 유지한다.
      fileEventAdapter.failOutbox(outbox.getId(), nextAttempts, safeMessage(exception));
      return;
    }
    if (nextAttempts < MAX_OUTBOX_ATTEMPTS) {
      fileEventAdapter.failOutbox(outbox.getId(), nextAttempts, safeMessage(exception));
      return;
    }

    if ("PRODUCT_DRAFT_CREATE".equals(outbox.getEventType())) {
      try {
        fileEventAdapter.scheduleProductDraftCleanup(outbox, Instant.now());
      } catch (Exception schedulingFailure) {
        fileEventAdapter.failOutbox(outbox.getId(), nextAttempts, safeMessage(schedulingFailure));
        throw schedulingFailure;
      }
      return;
    }
    if (!fileEventAdapter.terminalFailOutbox(outbox.getId())) return;

    // 최대 재시도 초과 시 별도 cleanup outbox를 생성해 S3 정리를 재시도 가능하게 남긴다.
    fileEventAdapter.createTerminalFailureCleanupOutbox(
        outbox.getUserSub(), cleanupKeys(outbox.getExpectedObjectKeys()), Instant.now());
  }

  private static List<String> cleanupKeys(List<String> expectedKeys) {
    if (expectedKeys == null || expectedKeys.stream().noneMatch(EmojiArchiveUpload::isArchiveKey)) {
      return expectedKeys;
    }
    List<String> keys = new ArrayList<>(expectedKeys);
    for (String coverKey : expectedKeys) {
      if (coverKey == null || !coverKey.startsWith("public/")) continue;
      for (int i = 1; i <= EmojiArchiveUpload.IMAGE_COUNT; i++) {
        keys.add(EmojiArchiveUpload.imageKey(coverKey, i));
      }
    }
    return keys;
  }

  @Override
  public void cleanupWorkflowFiles(FileOutboxWorkflowResult outbox) {
    cleanupS3Objects(outbox.getExpectedObjectKeys());
    var stored =
        fileEventAdapter
            .getOutbox(outbox.getId())
            .orElseThrow(() -> FileCustomException.operationFailed("보상 Outbox를 찾을 수 없습니다."));
    fileEventAdapter.cleanupProductFileMetadata(stored, outbox.getExpectedObjectKeys());
  }

  private static String safeMessage(Exception e) {
    String message = (e == null ? "" : e.getMessage());
    if (message == null) message = "";
    return message.length() > 500 ? message.substring(0, 500) : message;
  }

  private void failCleanupOutbox(GetFileOutboxResult outbox, Exception exception, Instant now) {
    long nextAttempts = Math.max(0L, outbox.getAttempts()) + 1L;
    if (nextAttempts >= MAX_OUTBOX_ATTEMPTS) {
      fileEventAdapter.terminalFailOutbox(outbox.getId());
      return;
    }

    fileEventAdapter.failOutbox(outbox.getId(), nextAttempts, safeMessage(exception));
  }

  private void cleanupS3Objects(List<String> keys) {
    if (keys == null || keys.isEmpty()) return;

    List<String> publicKeys =
        keys.stream().filter(key -> key != null && key.startsWith("public/")).toList();
    List<String> privateKeys =
        keys.stream().filter(key -> key != null && !key.startsWith("public/")).toList();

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
        .eventType(outbox.getEventType())
        .workflowPayload(outbox.getWorkflowPayload())
        .expectedObjectKeys(outbox.getExpectedObjectKeys())
        .attempts(outbox.getAttempts())
        .build();
  }
}
