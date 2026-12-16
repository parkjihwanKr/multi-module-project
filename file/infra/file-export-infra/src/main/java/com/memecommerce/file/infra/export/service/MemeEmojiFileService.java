package com.memecommerce.file.infra.export.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.export.repository.FileDdbOutboundAdapterImplV1;
import com.memecommerce.file.infra.export.validator.MemeEmojiFileCommandValidator;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.file.port.export.usecase.command.memeemoji.DeleteMemeEmojiImageCommand;
import com.memecommerce.file.port.export.usecase.command.memeemoji.PatchMemeEmojiImageCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiFileService {

  private final MemeEmojiFileCommandValidator validator;
  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileDdbOutboundAdapterImplV1 adapter;
  private final ObjectStoragePort objectStorage;
  private final String publicBucket;

  public List<FileSnapshot> createMemeEmojiImageFiles(CreateMemeEmojiImageCommand command) {
    List<CreateMemeEmojiImageCommand.FileItem> cleaned = validator.validateCreate(command);

    String userSub = command.getUserSub().trim();

    Instant now = Instant.now(clock);
    List<UploadFile> uploadFiles = new ArrayList<>(cleaned.size());

    for (CreateMemeEmojiImageCommand.FileItem fileRequest : cleaned) {
      String fileId = buildFileId(FileConstant.MEME_EMOJI_IMAGE, now, UUID.randomUUID());

      uploadFiles.add(
          fileFactory.from(
              userSub,
              fileId,
              fileRequest.getFileKey(),
              publicBucket,
              userSub,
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

  public List<FileSnapshot> replaceMemeEmojiImageFiles(PatchMemeEmojiImageCommand command) {
    List<CreateMemeEmojiImageCommand.FileItem> cleaned = validator.validatePatch(command);

    String userSub = command.getUserSub().trim();
    String requiredPrefix = validator.requiredMemeEmojiImagePrefix(command.getMemeEmojiId());

    List<String> deleteKeys =
        adapter.listByUserAndType(userSub, FileConstant.MEME_EMOJI_IMAGE).stream()
            .map(UploadFile::getKey)
            .filter(Objects::nonNull)
            .filter(key -> key.startsWith(requiredPrefix))
            .distinct()
            .toList();

    Instant now = Instant.now(clock);
    List<UploadFile> newUploadFiles = new ArrayList<>(cleaned.size());

    for (CreateMemeEmojiImageCommand.FileItem fileRequest : cleaned) {
      String fileId = buildFileId(FileConstant.MEME_EMOJI_IMAGE, now, UUID.randomUUID());

      newUploadFiles.add(
          fileFactory.from(
              userSub,
              fileId,
              fileRequest.getFileKey(),
              publicBucket,
              userSub,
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
      List<UploadFile> oldFiles = adapter.findAllByUserAndKeys(userSub, deleteKeys);

      List<String> oldFileIds =
          oldFiles.stream().map(UploadFile::getFileId).filter(Objects::nonNull).distinct().toList();

      if (!oldFileIds.isEmpty()) {
        adapter.deleteAll(userSub, oldFileIds);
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

  public void deleteMemeEmojiImageFiles(DeleteMemeEmojiImageCommand command) {
    if (command == null || command.isEmpty()) return;

    List<String> deleteKeys = validator.validateDelete(command);
    if (deleteKeys.isEmpty()) return;

    String userSub = command.getUserSub().trim();

    objectStorage.deleteAllBatch(publicBucket, deleteKeys);

    List<UploadFile> oldFiles = adapter.findAllByUserAndKeys(userSub, deleteKeys);

    List<String> oldFileIds =
        oldFiles.stream().map(UploadFile::getFileId).filter(Objects::nonNull).distinct().toList();

    if (!oldFileIds.isEmpty()) {
      adapter.deleteAll(userSub, oldFileIds);
    }
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
