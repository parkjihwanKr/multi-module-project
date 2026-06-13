package com.memecommerce.file.infra.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.port.repository.FileQueryRepositoryV1;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.repository.FileTxnRepositoryV1;
import com.memecommerce.file.port.usecase.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.port.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.emoji.CreateEmojiFileItemCommand;
import com.memecommerce.file.port.usecase.command.emoji.DeleteEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.emoji.EmojiFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.emoji.PatchEmojiFileCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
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

  private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileQueryRepositoryV1 fileQueryRepository;
  private final FileTxnRepositoryV1 fileTxnRepository;
  private final ObjectStoragePort objectStorage;
  private final String privateBucket;
  private final FileCleanupOutboxRepositoryV1 fileCleanupOutboxRepository;

  public List<FileSnapshot> createEmojiImageFiles(
      CreateEmojiFileCommand command) {

    // 1) 요청 검증
    FileAssert.requireNonNull("command", command);
    FileAssert.requireNonBlank("userSub", command.getUserSub());
    FileAssert.requireNonBlank("pubId", command.getPubId());
    FileAssert.requireNonBlank("nickname", command.getNickname());
    FileAssert.requireNonNull("fileRequests", command.getFileRequests());
    FileAssert.require(!command.getFileRequests().isEmpty(), "적어도 하나의 파일은 필요합니다.");

    // 2) 파일 요청 정규화
    List<CreateEmojiFileItemCommand> cleaned = command.getFileRequests().stream()
        .filter(Objects::nonNull)
        .map(fileRequest -> CreateEmojiFileItemCommand.of(
            fileRequest.getSize(),
            trimToNull(fileRequest.getMimeType()),
            trimToNull(fileRequest.getFileKey()),
            trimToNull(fileRequest.getOriginalFilename())))
        .filter(fileRequest -> fileRequest.getFileKey() != null && !fileRequest.getFileKey().isBlank())
        .distinct()
        .toList();

    FileAssert.require(!cleaned.isEmpty(), "파일 리스트가 비어있습니다.");

    // 3) 파일 정책 검증
    validateEmojiImagePolicy(command.getPubId(), cleaned);

    // 4) 업로드 메타 생성
    Instant now = Instant.now(clock);
    List<UploadFile> uploadFiles = new ArrayList<>(cleaned.size());

    for (CreateEmojiFileItemCommand fileRequest : cleaned) {
      String fileId = buildFileId(FileConstant.EMOJI_DRAFT_IMAGE, now, UUID.randomUUID());

      uploadFiles.add(
          fileFactory.fromWithPubId(
              command.getUserSub(),
              fileId,
              fileRequest.getFileKey(),
              command.getPubId(),
              privateBucket,
              command.getNickname(),
              fileRequest.getMimeType(),
              fileRequest.getSize(),
              now));
    }

    // 5) 메타 저장
    fileTxnRepository.putAll(uploadFiles);

    // 6) 스냅샷 반환
    return FileSnapshot.ofList(uploadFiles);
  }

  public EmojiFileCleanupCommand createEmojiImageFilesWithCleanupHandle(
      CreateEmojiFileCommand command) {
    List<FileSnapshot> snapshots = createEmojiImageFiles(command);
    if (snapshots == null || snapshots.isEmpty()) {
      return EmojiFileCleanupCommand.empty(command.getUserSub());
    }

    List<String> skList = snapshots.stream()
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

    fileCleanupOutboxRepository.put(
        CreateFileCleanupOutboxCommand.of(
            command.getUserSub(),
            command.getPkList(),
            command.getSkList(),
            Instant.now(clock)));
  }

  public List<FileSnapshot> replaceEmojiImageFiles(
      PatchEmojiFileCommand command) {
    // 2) 신규 파일 요청 정규화
    List<CreateEmojiFileItemCommand> cleaned = command.getFileRequests().stream()
        .filter(Objects::nonNull)
        .map(fileRequest -> CreateEmojiFileItemCommand.of(
            fileRequest.getSize(),
            trimToNull(fileRequest.getMimeType()),
            trimToNull(fileRequest.getFileKey()),
            trimToNull(fileRequest.getOriginalFilename())))
        .filter(fileRequest -> fileRequest.getFileKey() != null && !fileRequest.getFileKey().isBlank())
        .distinct()
        .toList();

    FileAssert.require(!cleaned.isEmpty(), "파일 리스트가 비어있습니다.");

    // 3) 파일 정책 검증
    validateEmojiImagePolicy(command.getPubId(), cleaned);

    // 4) 삭제 대상 key 정규화
    List<String> deleteKeys = command.getDeleteFileKeys() == null ? List.of()
        : command.getDeleteFileKeys().stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(key -> !key.isBlank())
            .distinct()
            .toList();

    // 5) 신규 업로드 메타 생성
    Instant now = Instant.now(clock);
    List<UploadFile> newUploadFiles = new ArrayList<>(cleaned.size());

    for (CreateEmojiFileItemCommand fileRequest : cleaned) {
      String fileId = buildFileId(FileConstant.EMOJI_DRAFT_IMAGE, now, UUID.randomUUID());

      newUploadFiles.add(
          fileFactory.fromWithPubId(
              command.getUserSub(),
              fileId,
              fileRequest.getFileKey(),
              command.getPubId(),
              privateBucket,
              command.getNickname(),
              fileRequest.getMimeType(),
              fileRequest.getSize(),
              now));
    }

    // 6) 신규 메타 저장
    try {
      fileTxnRepository.putAll(newUploadFiles);
    } catch (Exception e) {
      try {
        List<String> newKeys = newUploadFiles.stream()
            .map(UploadFile::getKey)
            .filter(Objects::nonNull)
            .distinct()
            .toList();

        if (!newKeys.isEmpty()) {
          objectStorage.deleteAllBatch(privateBucket, newKeys);
        }
      } catch (Exception ignore) {}
      throw e;
    }

    // 7) 기존 S3 파일 삭제
    if (!deleteKeys.isEmpty()) {
      objectStorage.deleteAllBatch(privateBucket, deleteKeys);
    }

    // 8) 기존 메타 삭제
    if (!deleteKeys.isEmpty()) {
      List<UploadFile> oldFiles = fileQueryRepository.findAllByUserAndKeys(command.getUserSub(), deleteKeys);

      List<String> oldFileIds = oldFiles.stream()
          .map(UploadFile::getFileId)
          .filter(Objects::nonNull)
          .distinct()
          .toList();

      if (!oldFileIds.isEmpty()) {
        fileTxnRepository.deleteAll(command.getUserSub(), oldFileIds);
      }
    }

    // 9) 스냅샷 반환
    return FileSnapshot.ofList(newUploadFiles);
  }

  public FileSnapshot getSnapshotByPubId(String pubId) {
    UploadFile file = fileQueryRepository.getByPubId(pubId).orElseThrow(
        ()-> new FileCustomException(FileExceptionCode.NOT_FOUND));
    String bucket = trimToNull(file.getBucket());
    if (bucket == null) {
      bucket = privateBucket;
    }
    if (!objectStorage.exists(bucket, file.getKey())) {
      throw new FileCustomException(FileExceptionCode.NOT_FOUND);
    }
    return FileSnapshot.from(file);
  }

  public void deleteEmojiImageFiles(DeleteEmojiFileCommand command) {
    if (command == null || command.isEmpty()) return;

    List<String> deleteKeys = command.getFileKeys().stream()
        .filter(Objects::nonNull)
        .map(String::trim)
        .filter(key -> !key.isBlank())
        .distinct()
        .toList();
    if (deleteKeys.isEmpty()) return;

    objectStorage.deleteAllBatch(privateBucket, deleteKeys);

    List<UploadFile> oldFiles =
        fileQueryRepository.findAllByUserAndKeys(command.getUserSub(), deleteKeys);
    List<String> oldFileIds = oldFiles.stream()
        .map(UploadFile::getFileId)
        .filter(Objects::nonNull)
        .distinct()
        .toList();

    if (!oldFileIds.isEmpty()) {
      fileTxnRepository.deleteAll(command.getUserSub(), oldFileIds);
    }
  }

  private static boolean validateEmojiImagePolicy(
      String pubId, List<CreateEmojiFileItemCommand> fileRequests) {

    // 1) 사이즈 및 mime 검증
    for (CreateEmojiFileItemCommand fileRequest : fileRequests) {
      FileAssert.require(
          fileRequest.getSize() > 0 && fileRequest.getSize() <= MAX_IMAGE_BYTES,
          "invalid size: " + fileRequest.getSize());

      FileAssert.require(
          FileExts.isAllowedImageMime(fileRequest.getMimeType()),
          "지원하지 않는 mime type : " + fileRequest.getMimeType());
    }

    // 2) key prefix 검증
    KeyStrategy keyStrategy = KeyStrategy.defaultFor(FileType.EMOJI_DRAFT_IMAGE, null);
    String requiredPrefix = keyStrategy.prefixFor(pubId);

    for (CreateEmojiFileItemCommand fileRequest : fileRequests) {
      FileAssert.require(
          fileRequest.getFileKey().startsWith(requiredPrefix),
          "emoji image key prefix가 올바르지 않습니다. requiredPrefix="
              + requiredPrefix
              + ", key="
              + fileRequest.getFileKey());
    }

    return keyStrategy.isPublic();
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
