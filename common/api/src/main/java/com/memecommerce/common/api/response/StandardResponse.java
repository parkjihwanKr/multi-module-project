package com.memecommerce.common.api.response;

import lombok.Getter;

@Getter
public class StandardResponse<T> {

  private static final String SUCCESS_MESSAGE = "success";

  private final int statusCode;
  private final boolean ok;
  private final T data;
  private final String message;

  private StandardResponse(int statusCode, boolean ok, T data, String message) {
    this.statusCode = statusCode;
    this.ok = ok;
    this.data = data;
    this.message = message;
  }

  public static <T> StandardResponse<T> ok(T data) {
    return new StandardResponse<>(200, true, data, SUCCESS_MESSAGE);
  }

  public static <T> StandardResponse<T> accepted(T data) {
    return new StandardResponse<>(202, true, data, SUCCESS_MESSAGE);
  }

  public static StandardResponse<Void> ok() {
    return new StandardResponse<>(200, true, null, SUCCESS_MESSAGE);
  }

  public static StandardResponse<ErrorCodeMessage> error(
      int statusCode,
      String errorCode,
      String message
  ) {
    return new StandardResponse<>(
        statusCode,
        false,
        ErrorCodeMessage.of(errorCode, message),
        message
    );
  }

  @Getter
  public static class ErrorCodeMessage {
    private final String errorCode;
    private final String message;

    private ErrorCodeMessage(String errorCode, String message) {
      this.errorCode = errorCode;
      this.message = message;
    }

    public static ErrorCodeMessage of(String errorCode, String message) {
      return new ErrorCodeMessage(errorCode, message);
    }
  }
}
