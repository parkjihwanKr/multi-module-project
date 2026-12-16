package com.memecommerce.product.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class ProductCustomException extends BusinessException {
  private final ProductExceptionCode code;

  public ProductExceptionCode getCode() {
    return code;
  }

  public ProductCustomException(ProductExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public ProductCustomException(ProductExceptionCode code, Throwable cause) {
    this(code);
    initCause(cause);
  }

  public ProductCustomException(ProductExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public static ProductCustomException invalidArgument(String message) {
    return new ProductCustomException(ProductExceptionCode.INVALID_ARGUMENT, message);
  }

  public static ProductCustomException invalidArgument(String message, Throwable cause) {
    var exception = invalidArgument(message);
    exception.initCause(cause);
    return exception;
  }

  public static ProductCustomException invalidArgument(Throwable cause) {
    return invalidArgument(ProductExceptionCode.INVALID_ARGUMENT.getMessage(), cause);
  }

  public static ProductCustomException operationFailed(String message) {
    return new ProductCustomException(ProductExceptionCode.OPERATION_FAILED, message);
  }

  public static ProductCustomException operationFailed(String message, Throwable cause) {
    var exception = operationFailed(message);
    exception.initCause(cause);
    return exception;
  }

  public static ProductCustomException operationFailed(Throwable cause) {
    return operationFailed(ProductExceptionCode.OPERATION_FAILED.getMessage(), cause);
  }
}
