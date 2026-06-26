package com.memecommerce.file.infra.export.validator;

import com.memecommerce.common.utils.FileExts;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class FileCommandValidatorSupport {
  public void requireNotNull(String name, Object value) {
    if (value == null) {
      throw new FileCustomException(
          FileExceptionCode.REQUIRED_FIELDS,
          name + "는 필수입니다.");
    }
  }

  public String requireNonBlank(String name, String value) {
    String trimmed = trimToNull(value);

    if (trimmed == null) {
      throw new FileCustomException(
          FileExceptionCode.REQUIRED_FIELDS,
          name + "는 필수입니다.");
    }

    return trimmed;
  }

  public void requireNonNull(String name, Object value) {
    if (value == null) {
      throw new FileCustomException(
          FileExceptionCode.REQUIRED_FIELDS,
          name + "는 필수입니다.");
    }
  }

  public String trimToNull(String value) {
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }

  public List<String> normalizeKeyList(List<String> keys) {
    if (keys == null || keys.isEmpty()) {
      return List.of();
    }

    List<String> normalized = new ArrayList<>();
    Set<String> seen = new LinkedHashSet<>();

    for (String key : keys) {
      String normalizedKey = trimToNull(key);

      if (normalizedKey == null) {
        continue;
      }

      if (!seen.add(normalizedKey)) {
        continue;
      }

      normalized.add(normalizedKey);
    }

    return List.copyOf(normalized);
  }

  public void requireFileListNotEmpty(String message, List<?> values) {
    if (values == null || values.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY,
          message);
    }
  }

  public void validateImageSize(Long size, long maxBytes) {
    if (size == null) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILE_META,
          "파일 크기는 필수입니다.");
    }

    if (size < 0) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILE_META,
          "파일 크기는 0 이상이어야 합니다.");
    }

    if (size > maxBytes) {
      throw new FileCustomException(
          FileExceptionCode.FILE_TOO_LARGE,
          "파일 크기가 제한을 초과했습니다. size=" + size);
    }
  }

  public void validateImageSize(long size, long maxBytes) {
    if (size <= 0) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILE_META,
          "파일 크기는 0보다 커야 합니다.");
    }

    if (size > maxBytes) {
      throw new FileCustomException(
          FileExceptionCode.FILE_TOO_LARGE,
          "파일 크기가 제한을 초과했습니다. size=" + size);
    }
  }

  public void validateImageMimeType(String mimeType) {
    String normalizedMimeType = requireNonBlank("mimeType", mimeType);

    if (!FileExts.isAllowedImageMime(normalizedMimeType)) {
      throw new FileCustomException(
          FileExceptionCode.UNSUPPORTED_TYPE,
          "지원하지 않는 이미지 MIME 타입입니다. mimeType=" + normalizedMimeType);
    }
  }

  public void validateFileKeyPrefix(String domainName, String requiredPrefix, String fileKey) {
    String requiredFileKey = requireNonBlank("fileKey", fileKey);

    if (!requiredFileKey.startsWith(requiredPrefix)) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILE_KEY_PREFIX,
          domainName + " image key prefix가 올바르지 않습니다. requiredPrefix="
              + requiredPrefix
              + ", key="
              + requiredFileKey);
    }
  }
}