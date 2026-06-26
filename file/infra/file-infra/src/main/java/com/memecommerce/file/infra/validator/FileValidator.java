package com.memecommerce.file.infra.validator;

import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;

public class FileValidator {

  public String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          name + "는 필수입니다.");
    }
    return value.trim();
  }

  public String requireCleanupTargetPk(String pk) {
    return requireNonBlank("파일 정리 대상 pk", pk);
  }

  public String requireCleanupTargetSk(String sk) {
    return requireNonBlank("파일 정리 대상 sk", sk);
  }
}