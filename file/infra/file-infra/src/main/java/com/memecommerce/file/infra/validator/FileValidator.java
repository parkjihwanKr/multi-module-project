package com.memecommerce.file.infra.validator;

import java.util.List;

public class FileValidator {
  public FileValidator(){}

  public void requireDynamoDbClient(Object dynamoDbClient) {
    if (dynamoDbClient == null) {
      throw new IllegalArgumentException("dynamoDbClient is required");
    }
  }

  public String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " is required");
    }
    return value.trim();
  }

  public String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }

  public boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  public void requireSameSize(String leftName, List<String> left,
      String rightName, List<String> right) {
    if (left == null || right == null || left.size() != right.size()) {
      throw new IllegalArgumentException(leftName + ", " + rightName + " size mismatch");
    }
  }
}
