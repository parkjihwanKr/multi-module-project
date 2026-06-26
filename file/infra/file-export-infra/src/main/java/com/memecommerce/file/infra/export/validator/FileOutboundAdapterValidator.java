package com.memecommerce.file.infra.export.validator;

import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import java.util.List;

public class FileOutboundAdapterValidator {

  public String trimToNull(String value) {
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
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

  public void requireSameSize(
      String leftName, List<String> left,
      String rightName, List<String> right) {
    if (left == null || right == null) {
      throw new FileCustomException(
          FileExceptionCode.REQUIRED_FIELDS,
          leftName + ", " + rightName + "는 필수입니다.");
    }

    if (left.size() != right.size()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          leftName + ", " + rightName + "의 크기가 일치하지 않습니다.");
    }
  }
}