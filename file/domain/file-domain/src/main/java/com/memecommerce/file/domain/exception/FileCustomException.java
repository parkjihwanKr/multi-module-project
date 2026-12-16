package com.memecommerce.file.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;
import lombok.Getter;

@Getter
public class FileCustomException extends BusinessException {
  private final FileExceptionCode code;

  public FileCustomException(FileExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public FileCustomException(FileExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public static FileCustomException invalidArgument(String message) {
    return new FileCustomException(FileExceptionCode.INVALID_ARGUMENT, message);
  }

  public static FileCustomException invalidArgument(String message, Throwable cause) {
    var exception = invalidArgument(message);
    exception.initCause(cause);
    return exception;
  }

  public static FileCustomException invalidArgument(Throwable cause) {
    return invalidArgument(FileExceptionCode.INVALID_ARGUMENT.getMessage(), cause);
  }

  public static FileCustomException operationFailed(String message) {
    return new FileCustomException(FileExceptionCode.OPERATION_FAILED, message);
  }

  public static FileCustomException operationFailed(String message, Throwable cause) {
    var exception = operationFailed(message);
    exception.initCause(cause);
    return exception;
  }

  public static FileCustomException operationFailed(Throwable cause) {
    return operationFailed(FileExceptionCode.OPERATION_FAILED.getMessage(), cause);
  }
}
