package com.memecommerce.file.port.create.usecase.command;

import java.util.Objects;

public final class CreateFileCommand {

  private final String sub;
  private final String pubId;
  private final String key;
  private final String originalFilename;
  private final String mimeType;
  private final Long size;
  private final String type;
  private final String productName;

  private CreateFileCommand(
      String sub,
      String pubId,
      String key,
      String originalFilename,
      String mimeType,
      Long size,
      String type,
      String productName) {
    this.sub = requireNonBlank("sub", sub);
    this.pubId = requireNonBlank("pubId", pubId);
    this.key = requireNonBlank("key", key);
    this.originalFilename = requireNonBlank("originalFilename", originalFilename);
    this.mimeType = requireNonBlank("mimeType", mimeType);
    this.size = requirePositive("size", size);
    this.type = requireNonBlank("type", type);
    this.productName = normalizeBlankToNull(productName);
  }

  public static CreateFileCommand of(
      String sub,
      String pubId,
      String key,
      String originalFilename,
      String mimeType,
      Long size,
      String type,
      String productName) {
    return new CreateFileCommand(
        sub,
        pubId,
        key,
        originalFilename,
        mimeType,
        size,
        type,
        productName);
  }

  public String getSub() {
    return sub;
  }

  public String getPubId() {
    return pubId;
  }

  public String getKey() {
    return key;
  }

  public String getOriginalFilename() {
    return originalFilename;
  }

  public String getMimeType() {
    return mimeType;
  }

  public Long getSize() {
    return size;
  }

  public String getType() {
    return type;
  }

  public String getProductName() {
    return productName;
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }
    return value.trim();
  }

  private static Long requirePositive(String fieldName, Long value) {
    Objects.requireNonNull(value, fieldName + " is required");
    if (value < 1) {
      throw new IllegalArgumentException(fieldName + " must be positive");
    }
    return value;
  }

  private static String normalizeBlankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }
}
