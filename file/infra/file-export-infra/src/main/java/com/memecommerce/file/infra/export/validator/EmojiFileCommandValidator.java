package com.memecommerce.file.infra.export.validator;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.CreateEmojiFileItemCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.DeleteEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.EmojiFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.PatchEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.PatchEmojiFileItemCommand;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class EmojiFileCommandValidator {

  private final FileCommandValidatorSupport support;

  public EmojiFileCommandValidator(FileCommandValidatorSupport support) {
    this.support = requireSupport(support);
  }

  public void validateCreate(CreateEmojiFileCommand command) {
    support.requireNotNull("CreateEmojiFileCommand", command);

    support.requireNonBlank("userSub", command.getUserSub());
    support.requireNonBlank("pubId", command.getPubId());
    support.requireNonBlank("nickname", command.getNickname());

    List<CreateEmojiFileItemCommand> fileRequests =
        normalizeCreateFileRequests(command.getFileRequests());

    validateEmojiImagePolicy(command.getPubId(), fileRequests);
  }

  public void validatePatch(PatchEmojiFileCommand command) {
    support.requireNotNull("PatchEmojiFileCommand", command);

    support.requireNonBlank("userSub", command.getUserSub());
    support.requireNonBlank("pubId", command.getPubId());
    support.requireNonBlank("nickname", command.getNickname());

    List<String> deleteFileKeys = normalizeDeleteFileKeys(command.getDeleteFileKeys());
    if (deleteFileKeys.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "삭제할 파일 키들이 존재하지 않습니다.");
    }

    List<CreateEmojiFileItemCommand> fileRequests =
        normalizePatchFileRequests(command.getFileRequests());

    validateEmojiImagePolicy(command.getPubId(), fileRequests);
  }

  public void validateDelete(DeleteEmojiFileCommand command) {
    support.requireNotNull("DeleteEmojiFileCommand", command);
    support.requireNonBlank("userSub", command.getUserSub());

    List<String> fileKeys = normalizeDeleteFileKeys(command.getFileKeys());
    if (fileKeys.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "삭제할 파일 키들이 존재하지 않습니다.");
    }
  }

  public void validateCleanup(EmojiFileCleanupCommand command) {
    support.requireNotNull("EmojiFileCleanupCommand", command);

    support.requireNonBlank("userSub", command.getUserSub());

    List<String> pkList = command.getPkList();
    List<String> skList = command.getSkList();

    if (pkList == null || pkList.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "파일 정리 대상 pk 목록이 비어 있습니다.");
    }

    if (skList == null || skList.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "파일 정리 대상 sk 목록이 비어 있습니다.");
    }

    if (pkList.size() != skList.size()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          "파일 정리 대상 pk, sk 목록의 크기가 일치하지 않습니다.");
    }

    for (String pk : pkList) {
      support.requireNonBlank("pk", pk);
    }

    for (String sk : skList) {
      support.requireNonBlank("sk", sk);
    }

    List<FileSnapshot> fileSnapshots = command.getFileSnapshots();
    if (fileSnapshots == null) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          "파일 스냅샷 목록은 null일 수 없습니다.");
    }
  }

  public List<CreateEmojiFileItemCommand> normalizeCreateFileRequests(
      List<CreateEmojiFileItemCommand> fileRequests
  ) {
    if (fileRequests == null || fileRequests.isEmpty()) {
      throw new FileCustomException(FileExceptionCode.INVALID_FILES_EMPTY);
    }

    List<CreateEmojiFileItemCommand> normalized = new ArrayList<>();
    Set<String> seenFileKeys = new LinkedHashSet<>();

    for (CreateEmojiFileItemCommand fileRequest : fileRequests) {
      if (fileRequest == null) {
        continue;
      }

      long size = fileRequest.getSize();
      String mimeType = support.trimToNull(fileRequest.getMimeType());
      String fileKey = support.trimToNull(fileRequest.getFileKey());
      String originalFilename = support.trimToNull(fileRequest.getOriginalFilename());

      if (fileKey == null) {
        continue;
      }

      if (!seenFileKeys.add(fileKey)) {
        continue;
      }

      validateFileItem(size, mimeType, fileKey, originalFilename);

      normalized.add(CreateEmojiFileItemCommand.of(
          size,
          mimeType,
          fileKey,
          originalFilename));
    }

    if (normalized.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "파일 리스트가 비어있습니다.");
    }

    return List.copyOf(normalized);
  }

  public List<CreateEmojiFileItemCommand> normalizePatchFileRequests(
      List<PatchEmojiFileItemCommand> fileRequests
  ) {
    if (fileRequests == null || fileRequests.isEmpty()) {
      throw new FileCustomException(FileExceptionCode.INVALID_FILES_EMPTY);
    }

    List<CreateEmojiFileItemCommand> normalized = new ArrayList<>();
    Set<String> seenFileKeys = new LinkedHashSet<>();

    for (PatchEmojiFileItemCommand fileRequest : fileRequests) {
      if (fileRequest == null) {
        continue;
      }

      long size = fileRequest.getSize();
      String mimeType = support.trimToNull(fileRequest.getMimeType());
      String fileKey = support.trimToNull(fileRequest.getFileKey());
      String originalFilename = support.trimToNull(fileRequest.getOriginalFilename());

      if (fileKey == null) {
        continue;
      }

      if (!seenFileKeys.add(fileKey)) {
        continue;
      }

      validateFileItem(size, mimeType, fileKey, originalFilename);

      normalized.add(CreateEmojiFileItemCommand.of(
          size,
          mimeType,
          fileKey,
          originalFilename));
    }

    if (normalized.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "파일 리스트가 비어있습니다.");
    }

    return List.copyOf(normalized);
  }

  public List<String> normalizeDeleteFileKeys(List<String> fileKeys) {
    return support.normalizeKeyList(fileKeys);
  }

  private void validateFileItem(
      long size,
      String mimeType,
      String fileKey,
      String originalFilename
  ) {
    support.validateImageSize(size, FileConstant.MAX_EMOJI_IMAGE_BYTES);
    support.requireNonBlank("mimeType", mimeType);
    support.requireNonBlank("fileKey", fileKey);
    support.requireNonBlank("originalFilename", originalFilename);
    support.validateImageMimeType(mimeType);
  }

  private void validateEmojiImagePolicy(
      String pubId,
      List<CreateEmojiFileItemCommand> fileRequests
  ) {
    KeyStrategy keyStrategy = KeyStrategy.defaultFor(FileType.EMOJI_DRAFT_IMAGE, null);
    String requiredPrefix = keyStrategy.prefixFor(support.requireNonBlank("pubId", pubId));

    for (CreateEmojiFileItemCommand fileRequest : fileRequests) {
      support.validateFileKeyPrefix("emoji", requiredPrefix, fileRequest.getFileKey());
    }
  }

  private static FileCommandValidatorSupport requireSupport(FileCommandValidatorSupport support) {
    if (support == null) {
      throw new FileCustomException(
          FileExceptionCode.REQUIRED_FIELDS,
          "FileCommandValidatorSupport는 필수입니다.");
    }

    return support;
  }
}