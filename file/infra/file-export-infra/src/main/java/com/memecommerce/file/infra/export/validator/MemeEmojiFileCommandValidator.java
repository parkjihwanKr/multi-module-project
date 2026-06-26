package com.memecommerce.file.infra.export.validator;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.port.export.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.file.port.export.usecase.command.memeemoji.DeleteMemeEmojiImageCommand;
import com.memecommerce.file.port.export.usecase.command.memeemoji.PatchMemeEmojiImageCommand;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MemeEmojiFileCommandValidator {

  private final FileCommandValidatorSupport support;

  public MemeEmojiFileCommandValidator(FileCommandValidatorSupport support) {
    this.support = requireSupport(support);
  }

  public List<CreateMemeEmojiImageCommand.FileItem> validateCreate(
      CreateMemeEmojiImageCommand command
  ) {
    support.requireNotNull("CreateMemeEmojiImageCommand", command);

    support.requireNonBlank("userSub", command.getUserSub());
    String memeEmojiId = support.requireNonBlank("memeEmojiId", command.getMemeEmojiId());

    List<CreateMemeEmojiImageCommand.FileItem> cleaned =
        normalizeCreateFileRequests(command.getFileRequests());

    validateMemeEmojiImagePolicy(memeEmojiId, cleaned);

    return cleaned;
  }

  public List<CreateMemeEmojiImageCommand.FileItem> validatePatch(
      PatchMemeEmojiImageCommand command
  ) {
    support.requireNotNull("PatchMemeEmojiImageCommand", command);

    support.requireNonBlank("userSub", command.getUserSub());
    String memeEmojiId = support.requireNonBlank("memeEmojiId", command.getMemeEmojiId());

    List<CreateMemeEmojiImageCommand.FileItem> cleaned =
        normalizePatchFileRequests(command.getFileRequests());

    validateMemeEmojiImagePolicy(memeEmojiId, cleaned);

    return cleaned;
  }

  public List<String> validateDelete(DeleteMemeEmojiImageCommand command) {
    support.requireNotNull("DeleteMemeEmojiImageCommand", command);
    support.requireNonBlank("userSub", command.getUserSub());

    List<String> deleteKeys = normalizeDeleteFileKeys(command.getFileKeys());
    if (deleteKeys.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "삭제할 파일 키들이 존재하지 않습니다.");
    }

    return deleteKeys;
  }

  public List<CreateMemeEmojiImageCommand.FileItem> normalizeCreateFileRequests(
      List<CreateMemeEmojiImageCommand.FileItem> fileRequests
  ) {
    if (fileRequests == null || fileRequests.isEmpty()) {
      throw new FileCustomException(FileExceptionCode.INVALID_FILES_EMPTY);
    }

    Map<String, CreateMemeEmojiImageCommand.FileItem> deduplicated = new LinkedHashMap<>();

    for (CreateMemeEmojiImageCommand.FileItem fileRequest : fileRequests) {
      if (fileRequest == null) {
        continue;
      }

      String fileKey = support.trimToNull(fileRequest.getFileKey());
      if (fileKey == null) {
        continue;
      }

      long size = fileRequest.getSize();
      String mimeType = support.trimToNull(fileRequest.getMimeType());
      String originalFilename = support.trimToNull(fileRequest.getOriginalFilename());
      Boolean isPrimary = fileRequest.getIsPrimary();

      validateFileItem(size, mimeType, fileKey, originalFilename, isPrimary);

      deduplicated.putIfAbsent(
          fileKey,
          CreateMemeEmojiImageCommand.FileItem.of(
              size,
              mimeType,
              fileKey,
              originalFilename,
              isPrimary));
    }

    if (deduplicated.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "파일 리스트가 비어 있습니다.");
    }

    return List.copyOf(deduplicated.values());
  }

  public List<CreateMemeEmojiImageCommand.FileItem> normalizePatchFileRequests(
      List<PatchMemeEmojiImageCommand.FileItem> fileRequests
  ) {
    if (fileRequests == null || fileRequests.isEmpty()) {
      throw new FileCustomException(FileExceptionCode.INVALID_FILES_EMPTY);
    }

    Map<String, CreateMemeEmojiImageCommand.FileItem> deduplicated = new LinkedHashMap<>();

    for (PatchMemeEmojiImageCommand.FileItem fileRequest : fileRequests) {
      if (fileRequest == null) {
        continue;
      }

      String fileKey = support.trimToNull(fileRequest.getFileKey());
      if (fileKey == null) {
        continue;
      }

      long size = fileRequest.getSize();
      String mimeType = support.trimToNull(fileRequest.getMimeType());
      String originalFilename = support.trimToNull(fileRequest.getOriginalFilename());
      Boolean isPrimary = fileRequest.getIsPrimary();

      validateFileItem(size, mimeType, fileKey, originalFilename, isPrimary);

      deduplicated.putIfAbsent(
          fileKey,
          CreateMemeEmojiImageCommand.FileItem.of(
              size,
              mimeType,
              fileKey,
              originalFilename,
              isPrimary));
    }

    if (deduplicated.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "파일 리스트가 비어 있습니다.");
    }

    return List.copyOf(deduplicated.values());
  }

  public List<String> normalizeDeleteFileKeys(List<String> fileKeys) {
    return support.normalizeKeyList(fileKeys);
  }

  public String requiredMemeEmojiImagePrefix(String memeEmojiId) {
    String requiredMemeEmojiId = support.requireNonBlank("memeEmojiId", memeEmojiId);

    KeyStrategy keyStrategy = new KeyStrategy.MemeEmojiImageKeyStrategy();
    return keyStrategy.prefixFor(requiredMemeEmojiId);
  }

  private void validateMemeEmojiImagePolicy(
      String memeEmojiId,
      List<CreateMemeEmojiImageCommand.FileItem> fileRequests
  ) {
    String requiredPrefix = requiredMemeEmojiImagePrefix(memeEmojiId);

    for (CreateMemeEmojiImageCommand.FileItem fileRequest : fileRequests) {
      support.validateFileKeyPrefix("meme-emoji", requiredPrefix, fileRequest.getFileKey());
    }
  }

  private void validateFileItem(
      long size,
      String mimeType,
      String fileKey,
      String originalFilename,
      Boolean isPrimary
  ) {
    support.validateImageSize(size, FileConstant.MAX_FILE_SIZE_BYTES);
    support.requireNonBlank("mimeType", mimeType);
    support.requireNonBlank("fileKey", fileKey);
    support.requireNonBlank("originalFilename", originalFilename);
    support.requireNonNull("isPrimary", isPrimary);
    support.validateImageMimeType(mimeType);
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