package com.memecommerce.file.infra.export.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.export.repository.FileDdbOutboundAdapterImplV1;
import com.memecommerce.file.infra.export.supoort.FileOutboxTargetUtils;
import com.memecommerce.file.infra.export.validator.PostFileCommandValidator;
import com.memecommerce.file.infra.outbox.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.infra.outbox.entity.FileOutboxTarget;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.port.export.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.post.CreatePostImageFilesCommand;
import com.memecommerce.file.port.export.usecase.command.post.ReplacePostImageFilesCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PostFileService {

  private final PostFileCommandValidator validator;
  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileDdbOutboundAdapterImplV1 adapter;
  private final ObjectStoragePort objectStorage;
  private final String publicBucket;
  private final FileOutboxRepositoryImplV1 outboxRepository;

  public List<StoredFileRef> createPostImageFiles(CreatePostImageFilesCommand command) {
    List<S3ObjectMeta> cleaned = validator.validateCreate(command);

    String userSub = command.getUserSub().trim();
    String nickname = command.getNickname().trim();

    Instant now = Instant.now(clock);
    List<UploadFile> uploadFiles = new ArrayList<>(cleaned.size());

    for (S3ObjectMeta meta : cleaned) {
      uploadFiles.add(
          fileFactory.from(
              userSub,
              buildFileId(FileConstant.POST_ASSET, now, UUID.randomUUID()),
              meta.getKey(),
              publicBucket,
              nickname,
              meta.getContentType(),
              meta.getSize(),
              now));
    }

    adapter.putAll(uploadFiles);

    return fileFactory.fromStoredFileRefList(uploadFiles);
  }

  public List<StoredFileRef> replacePostImageFiles(ReplacePostImageFilesCommand command) {
    List<String> deleteFileKeys = validator.validateReplaceDeleteFileKeys(command);
    String userSub = command.getUserSub().trim();

    if (!deleteFileKeys.isEmpty()) {
      List<UploadFile> oldFiles = adapter.findAllByUserAndKeys(userSub, deleteFileKeys);

      List<String> oldKeys = oldFiles == null
          ? List.of()
          : oldFiles.stream()
              .map(UploadFile::getKey)
              .filter(key -> key != null && !key.isBlank())
              .distinct()
              .toList();

      if (!oldKeys.isEmpty()) {
        objectStorage.deleteAllBatch(publicBucket, oldKeys);
      }

      List<String> oldFileIds = oldFiles == null
          ? List.of()
          : oldFiles.stream()
              .map(UploadFile::getFileId)
              .filter(fileId -> fileId != null && !fileId.isBlank())
              .distinct()
              .toList();

      if (!oldFileIds.isEmpty()) {
        adapter.deleteAll(userSub, oldFileIds);
      }
    }

    List<S3ObjectMeta> cleaned = validator.validateReplace(command);
    if (cleaned.isEmpty()) {
      return List.of();
    }

    return createPostImageFiles(
        CreatePostImageFilesCommand.of(
            cleaned,
            userSub,
            command.getNickname().trim()));
  }

  public void enqueuePostFileCleanupOutbox(EnqueueFileCleanupCommand command) {
    validator.validateCleanup(command);

    List<FileOutboxTarget> targets =
        FileOutboxTargetUtils.toTargets(command.getPkList(), command.getSkList());

    if (targets.isEmpty()) {
      return;
    }

    outboxRepository.put(
        CreateFileCleanupOutboxCommand.of(
            command.getUserSub(),
            targets,
            Instant.now(clock)));
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}