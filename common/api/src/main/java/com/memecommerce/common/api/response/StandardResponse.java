package com.memecommerce.common.api.response;

import lombok.Getter;

@Getter
public class StandardResponse<T> {

  private final int statusCode;
  private final boolean ok;
  private final T data;

  private StandardResponse(int statusCode, boolean ok, T data) {
    this.statusCode = statusCode;
    this.ok = ok;
    this.data = data;
  }

  public static <T> StandardResponse<T> ok(T data) {
    return new StandardResponse<>(200, true, data);
  }

  public static StandardResponse<Void> ok() {
    return new StandardResponse<>(200, true, null);
  }

  public static StandardResponse<ErrorCodeMessage> error(
      int statusCode,
      String errorCode,
      String message
  ) {
    return new StandardResponse<>(
        statusCode,
        false,
        ErrorCodeMessage.of(errorCode, message)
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