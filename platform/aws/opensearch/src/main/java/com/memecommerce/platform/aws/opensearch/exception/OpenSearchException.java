package com.memecommerce.platform.aws.opensearch.exception;

public final class OpenSearchException extends RuntimeException {

  private final int statusCode;
  private final String responseBody;

  private OpenSearchException(
      String message,
      int statusCode,
      String responseBody,
      Throwable cause
  ) {
    super(
        message,
        cause
    );

    this.statusCode = statusCode;
    this.responseBody = responseBody;
  }

  public static OpenSearchException responseFailure(
      int statusCode,
      String responseBody
  ) {
    return new OpenSearchException(
        "OpenSearch request failed. statusCode="
            + statusCode
            + ", body="
            + responseBody,
        statusCode,
        responseBody,
        null
    );
  }

  public static OpenSearchException requestFailure(
      Throwable cause
  ) {
    return new OpenSearchException(
        "Failed to execute OpenSearch request",
        -1,
        null,
        cause
    );
  }

  public static OpenSearchException responseReadFailure(
      Throwable cause
  ) {
    return new OpenSearchException(
        "Failed to read OpenSearch response",
        -1,
        null,
        cause
    );
  }

  public int statusCode() {
    return statusCode;
  }

  public String responseBody() {
    return responseBody;
  }
}