package com.memecommerce.file.infra.export.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.export.repository.FileDdbOutboundAdapterImplV1;
import com.memecommerce.file.infra.export.supoort.FileOutboxTargetUtils;
import com.memecommerce.file.infra.export.validator.EmojiFileCommandValidator;
import com.memecommerce.file.infra.outbox.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.infra.outbox.entity.FileOutboxTarget;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.CreateEmojiFileItemCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.DeleteEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.EmojiFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.PatchEmojiFileCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiFileService {

  private final EmojiFileCommandValidator validator;
  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileDdbOutboundAdapterImplV1 adapter;
  private final ObjectStoragePort objectStorage;
  private final String publicBucket;
  private final FileOutboxRepositoryImplV1 outboxRepository;

  public List<FileSnapshot> createEmojiImageFiles(CreateEmojiFileCommand command) {
    validator.validateCreate(command);

    List<CreateEmojiFileItemCommand> cleaned =
        validator.normalizeCreateFileRequests(command.getFileRequests());

    Instant now = Instant.now(clock);
    List<UploadFile> uploadFiles = new ArrayList<>(cleaned.size());

    for (CreateEmojiFileItemCommand fileRequest : cleaned) {
      String fileId = buildFileId(FileConstant.EMOJI_DRAFT_IMAGE, now, UUID.randomUUID());

      uploadFiles.add(
          fileFactory.fromWithPubId(
              command.getUserSub().trim(),
              fileId,
              fileRequest.getFileKey(),
              command.getPubId().trim(),
              publicBucket,
              command.getNickname().trim(),
              fileRequest.getMimeType(),
              fileRequest.getSize(),
              now));
    }

    adapter.putAll(uploadFiles);

    return FileSnapshot.ofList(
        uploadFiles,
        file ->
            FileSnapshot.of(
                file.getFileId(),
                file.getBucket(),
                file.getKey(),
                file.getContentType(),
                file.getCreatedAt(),
                file.getSize()));
  }

  public EmojiFileCleanupCommand createEmojiImageFilesWithCleanupHandle(
      CreateEmojiFileCommand command) {
    List<FileSnapshot> snapshots = createEmojiImageFiles(command);

    if (snapshots == null || snapshots.isEmpty()) {
      return EmojiFileCleanupCommand.empty(command.getUserSub());
    }

    List<String> skList =
        snapshots.stream()
            .map(FileSnapshot::getId)
            .filter(Objects::nonNull)
            .filter(id -> !id.isBlank())
            .toList();

    if (skList.isEmpty()) {
      return EmojiFileCleanupCommand.empty(command.getUserSub());
    }

    List<String> pkList = java.util.Collections.nCopies(skList.size(), command.getUserSub());

    return EmojiFileCleanupCommand.of(command.getUserSub(), pkList, skList, snapshots);
  }

  public void enqueueEmojiFileCleanupOutbox(EmojiFileCleanupCommand command) {
    if (command == null || command.isEmpty()) return;

    validator.validateCleanup(command);

    List<FileOutboxTarget> targets =
        FileOutboxTargetUtils.toTargets(command.getPkList(), command.getSkList());

    if (targets.isEmpty()) return;

    outboxRepository.put(
        CreateFileCleanupOutboxCommand.of(command.getUserSub(), targets, Instant.now(clock)));
  }

  public List<FileSnapshot> replaceEmojiImageFiles(PatchEmojiFileCommand command) {
    validator.validatePatch(command);

    List<CreateEmojiFileItemCommand> cleaned =
        validator.normalizePatchFileRequests(command.getFileRequests());

    List<String> deleteKeys = validator.normalizeDeleteFileKeys(command.getDeleteFileKeys());

    Instant now = Instant.now(clock);
    List<UploadFile> newUploadFiles = new ArrayList<>(cleaned.size());

    for (CreateEmojiFileItemCommand fileRequest : cleaned) {
      String fileId = buildFileId(FileConstant.EMOJI_DRAFT_IMAGE, now, UUID.randomUUID());

      newUploadFiles.add(
          fileFactory.fromWithPubId(
              command.getUserSub().trim(),
              fileId,
              fileRequest.getFileKey(),
              command.getPubId().trim(),
              publicBucket,
              command.getNickname().trim(),
              fileRequest.getMimeType(),
              fileRequest.getSize(),
              now));
    }

    try {
      adapter.putAll(newUploadFiles);
    } catch (Exception e) {
      try {
        List<String> newKeys =
            newUploadFiles.stream()
                .map(UploadFile::getKey)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (!newKeys.isEmpty()) {
          objectStorage.deleteAllBatch(publicBucket, newKeys);
        }
      } catch (Exception ignore) {
      }

      throw e;
    }

    if (!deleteKeys.isEmpty()) {
      objectStorage.deleteAllBatch(publicBucket, deleteKeys);
    }

    if (!deleteKeys.isEmpty()) {
      List<UploadFile> oldFiles =
          adapter.findAllByUserAndKeys(command.getUserSub().trim(), deleteKeys);

      List<String> oldFileIds =
          oldFiles.stream().map(UploadFile::getFileId).filter(Objects::nonNull).distinct().toList();

      if (!oldFileIds.isEmpty()) {
        adapter.deleteAll(command.getUserSub().trim(), oldFileIds);
      }
    }

    return FileSnapshot.ofList(
        newUploadFiles,
        file ->
            FileSnapshot.of(
                file.getFileId(),
                file.getBucket(),
                file.getKey(),
                file.getContentType(),
                file.getCreatedAt(),
                file.getSize()));
  }

  public FileSnapshot getSnapshotByPubId(String pubId) {
    UploadFile file =
        adapter
            .getByPubId(pubId)
            .orElseThrow(() -> new FileCustomException(FileExceptionCode.NOT_FOUND));

    String sourceBucket = trimToNull(file.getBucket());
    if (sourceBucket == null) {
      sourceBucket = publicBucket;
    }

    if (!objectStorage.exists(sourceBucket, file.getKey())) {
      throw new FileCustomException(FileExceptionCode.NOT_FOUND);
    }

    return FileSnapshot.of(
        file.getFileId(),
        file.getBucket(),
        file.getKey(),
        file.getContentType(),
        file.getCreatedAt(),
        file.getSize());
  }

  public void deleteEmojiImageFiles(DeleteEmojiFileCommand command) {
    if (command == null || command.isEmpty()) return;

    validator.validateDelete(command);

    List<String> deleteKeys = validator.normalizeDeleteFileKeys(command.getFileKeys());
    if (deleteKeys.isEmpty()) return;

    objectStorage.deleteAllBatch(publicBucket, deleteKeys);

    List<UploadFile> oldFiles =
        adapter.findAllByUserAndKeys(command.getUserSub().trim(), deleteKeys);

    List<String> oldFileIds =
        oldFiles.stream().map(UploadFile::getFileId).filter(Objects::nonNull).distinct().toList();

    if (!oldFileIds.isEmpty()) {
      adapter.deleteAll(command.getUserSub().trim(), oldFileIds);
    }
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
