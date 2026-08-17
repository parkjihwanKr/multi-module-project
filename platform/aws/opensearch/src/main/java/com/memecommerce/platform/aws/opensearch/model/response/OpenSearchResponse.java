package com.memecommerce.platform.aws.opensearch.model.response;

public final class OpenSearchResponse {

  private final int statusCode;
  private final String body;

  private OpenSearchResponse(
      int statusCode,
      String body
  ) {
    this.statusCode = statusCode;
    this.body = body;
  }

  public static OpenSearchResponse of(
      int statusCode,
      String body
  ) {
    return new OpenSearchResponse(
        statusCode,
        body
    );
  }

  public int statusCode() {
    return statusCode;
  }

  public String body() {
    return body;
  }

  public boolean isSuccessful() {
    return statusCode >= 200
        && statusCode < 300;
  }
}