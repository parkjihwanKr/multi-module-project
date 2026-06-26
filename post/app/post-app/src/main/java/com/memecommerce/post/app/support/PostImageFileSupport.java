package com.memecommerce.post.app.support;

import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PostImageFileSupport {
  private static final int MAX_IMAGE_COUNT = 10;

  private PostImageFileSupport() {
  }

  public static List<String> mergeImageKeys(
      List<String> requestedImageKeys, List<StoredFileRef> uploadedImages) {
    List<String> merged = new ArrayList<>(normalizeKeys(requestedImageKeys));

    if (uploadedImages != null) {
      uploadedImages.stream()
          .map(StoredFileRef::getKey)
          .filter(key -> key != null && !key.isBlank())
          .map(String::trim)
          .forEach(merged::add);
    }

    return merged.stream().distinct().toList();
  }

  public static List<String> mergeRequestedImageKeys(
      List<String> requestedImageKeys, List<S3ObjectMeta> uploadedImageMetas) {
    List<String> merged = new ArrayList<>(normalizeKeys(requestedImageKeys));

    if (uploadedImageMetas != null) {
      uploadedImageMetas.stream()
          .map(S3ObjectMeta::getKey)
          .filter(key -> key != null && !key.isBlank())
          .map(String::trim)
          .forEach(merged::add);
    }

    return merged.stream().distinct().toList();
  }

  public static List<String> normalizeKeys(List<String> keys) {
    if (keys == null) {
      return List.of();
    }

    return keys.stream()
        .filter(key -> key != null && !key.isBlank())
        .map(String::trim)
        .distinct()
        .toList();
  }

  public static void validateImageCount(List<String> imageKeyList) {
    if (imageKeyList != null && imageKeyList.size() > MAX_IMAGE_COUNT) {
      throw new PostCustomException(PostExceptionCode.MAX_IMAGE_COUNT);
    }
  }

  public static void validateRetainedKeys(
      List<String> requestedImageKeys, List<String> existingImageKeys) {
    List<String> existing = normalizeKeys(existingImageKeys);
    boolean hasUnknownKey = normalizeKeys(requestedImageKeys).stream()
        .anyMatch(key -> !existing.contains(key));

    if (hasUnknownKey) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
  }

  public static String resolveRepresentativeImageKey(
      String requestedRepresentativeImageKey, List<String> imageKeyList) {
    String representativeImageKey = trimToNull(requestedRepresentativeImageKey);
    List<String> keys = imageKeyList == null ? List.of() : imageKeyList;

    if (keys.isEmpty()) {
      if (representativeImageKey != null) {
        throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
      }
      return null;
    }

    if (representativeImageKey == null) {
      return keys.get(0);
    }

    if (!keys.contains(representativeImageKey)) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
    return representativeImageKey;
  }

  public static EnqueueFileCleanupCommand toCleanupHandle(
      String userSub, List<StoredFileRef> uploadedImages) {
    if (uploadedImages == null || uploadedImages.isEmpty()) {
      return EnqueueFileCleanupCommand.empty(userSub);
    }

    List<String> skList = uploadedImages.stream()
        .map(StoredFileRef::getFileId)
        .filter(fileId -> fileId != null && !fileId.isBlank())
        .toList();

    if (skList.isEmpty()) {
      return EnqueueFileCleanupCommand.empty(userSub);
    }

    return EnqueueFileCleanupCommand.of(
        userSub,
        Collections.nCopies(skList.size(), userSub),
        skList);
  }

  public static void enqueueCleanupQuietly(
      FileOutboundPortV1 fileOutboundPort,
      EnqueueFileCleanupCommand cleanupHandle,
      boolean fileTaskDone) {
    if (!fileTaskDone || cleanupHandle == null || cleanupHandle.isEmpty()) {
      return;
    }

    try {
      fileOutboundPort.enqueuePostFileCleanupOutbox(cleanupHandle);
    } catch (RuntimeException ignore) {
    }
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
