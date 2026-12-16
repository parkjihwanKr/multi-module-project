package com.memecommerce.order.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class OrderCustomException extends BusinessException {
  private final OrderExceptionCode code;

  public OrderCustomException(OrderExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public OrderCustomException(OrderExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public OrderExceptionCode getCode() {
    return code;
  }

  public static OrderCustomException from(BusinessException cause) {
    if (cause instanceof OrderCustomException exception) return exception;
    OrderExceptionCode code = switch (cause.getStatus()) {
      case 401, 403 -> OrderExceptionCode.UNAUTHORIZED;
      case 404 -> OrderExceptionCode.NOT_FOUND;
      case 409 -> OrderExceptionCode.CONFLICT;
      default -> cause.getStatus() >= 500 ? OrderExceptionCode.OPERATION_FAILED : OrderExceptionCode.INVALID_ARGUMENT;
    };
    var exception = new OrderCustomException(code, cause.getMessage());
    exception.initCause(cause);
    return exception;
  }

  public static OrderCustomException invalidArgument(String message) {
    return new OrderCustomException(OrderExceptionCode.INVALID_ARGUMENT, message);
  }

  public static OrderCustomException invalidArgument(String message, Throwable cause) {
    var exception = invalidArgument(message);
    exception.initCause(cause);
    return exception;
  }

  public static OrderCustomException invalidArgument(Throwable cause) {
    return invalidArgument(OrderExceptionCode.INVALID_ARGUMENT.getMessage(), cause);
  }

  public static OrderCustomException operationFailed(String message) {
    return new OrderCustomException(OrderExceptionCode.OPERATION_FAILED, message);
  }

  public static OrderCustomException operationFailed(String message, Throwable cause) {
    var exception = operationFailed(message);
    exception.initCause(cause);
    return exception;
  }

  public static OrderCustomException operationFailed(Throwable cause) {
    return operationFailed(OrderExceptionCode.OPERATION_FAILED.getMessage(), cause);
  }
}
