package com.memecommerce.file.infra.export.validator;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.port.export.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.post.CreatePostImageFilesCommand;
import com.memecommerce.file.port.export.usecase.command.post.ReplacePostImageFilesCommand;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PostFileCommandValidator {

  private final FileCommandValidatorSupport support;

  public PostFileCommandValidator(FileCommandValidatorSupport support) {
    this.support = requireSupport(support);
  }

  public List<S3ObjectMeta> validateCreate(CreatePostImageFilesCommand command) {
    support.requireNotNull("CreatePostImageFilesCommand", command);

    support.requireNonBlank("userSub", command.getUserSub());
    support.requireNonBlank("nickname", command.getNickname());

    List<S3ObjectMeta> cleaned = normalizePostImageMetaList(command.getFileMetaList());
    support.requireFileListNotEmpty("파일 리스트가 비어있습니다.", cleaned);

    validatePostImagePolicy(cleaned);

    return cleaned;
  }

  public List<S3ObjectMeta> validateReplace(ReplacePostImageFilesCommand command) {
    support.requireNotNull("ReplacePostImageFilesCommand", command);

    support.requireNonBlank("userSub", command.getUserSub());
    support.requireNonBlank("nickname", command.getNickname());

    if (command.getFileMetaList() == null || command.getFileMetaList().isEmpty()) {
      return List.of();
    }

    List<S3ObjectMeta> cleaned = normalizePostImageMetaList(command.getFileMetaList());
    if (cleaned.isEmpty()) {
      return List.of();
    }

    validatePostImagePolicy(cleaned);

    return cleaned;
  }

  public List<String> validateReplaceDeleteFileKeys(ReplacePostImageFilesCommand command) {
    support.requireNotNull("ReplacePostImageFilesCommand", command);
    support.requireNonBlank("userSub", command.getUserSub());

    return support.normalizeKeyList(command.getDeleteFileKeys());
  }

  public void validateCleanup(EnqueueFileCleanupCommand command) {
    support.requireNotNull("EnqueueFileCleanupCommand", command);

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
  }

  public List<S3ObjectMeta> normalizePostImageMetaList(List<S3ObjectMeta> fileMetaList) {
    if (fileMetaList == null || fileMetaList.isEmpty()) {
      throw new FileCustomException(FileExceptionCode.INVALID_FILES_EMPTY);
    }

    Map<String, S3ObjectMeta> deduplicated = new LinkedHashMap<>();

    for (S3ObjectMeta meta : fileMetaList) {
      if (meta == null) {
        continue;
      }

      String key = support.trimToNull(meta.getKey());
      if (key == null) {
        continue;
      }

      String contentType = support.trimToNull(meta.getContentType());
      Long size = meta.getSize();

      deduplicated.putIfAbsent(
          key,
          new S3ObjectMeta(
              key,
              contentType,
              size,
              null));
    }

    if (deduplicated.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          "파일 리스트가 비어있습니다.");
    }

    return List.copyOf(new ArrayList<>(deduplicated.values()));
  }

  private void validatePostImagePolicy(List<S3ObjectMeta> metas) {
    for (S3ObjectMeta meta : metas) {
      support.validateImageSize(meta.getSize(), FileConstant.MAX_POST_IMAGE_BYTES);
      support.validateImageMimeType(meta.getContentType());
      support.requireNonBlank("fileKey", meta.getKey());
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
