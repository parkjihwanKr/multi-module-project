package com.memecommerce.platform.aws.opensearch.model.request;

import java.util.Map;
import java.util.Objects;

public final class OpenSearchRequest {

  private final String method;
  private final String path;
  private final Map<String, String> queryParameters;
  private final String body;

  private OpenSearchRequest(
      String method,
      String path,
      Map<String, String> queryParameters,
      String body
  ) {
    this.method = Objects.requireNonNull(method);
    this.path = Objects.requireNonNull(path);
    this.queryParameters = queryParameters == null
        ? Map.of()
        : Map.copyOf(queryParameters);
    this.body = body;
  }

  public static OpenSearchRequest get(
      String path
  ) {
    return new OpenSearchRequest(
        "GET",
        path,
        Map.of(),
        null
    );
  }

  public static OpenSearchRequest get(
      String path,
      Map<String, String> queryParameters
  ) {
    return new OpenSearchRequest(
        "GET",
        path,
        queryParameters,
        null
    );
  }

  public static OpenSearchRequest post(
      String path,
      String body
  ) {
    return new OpenSearchRequest(
        "POST",
        path,
        Map.of(),
        body
    );
  }

  public static OpenSearchRequest post(
      String path,
      Map<String, String> queryParameters,
      String body
  ) {
    return new OpenSearchRequest(
        "POST",
        path,
        queryParameters,
        body
    );
  }

  public static OpenSearchRequest put(
      String path,
      String body
  ) {
    return new OpenSearchRequest(
        "PUT",
        path,
        Map.of(),
        body
    );
  }

  public static OpenSearchRequest delete(
      String path
  ) {
    return new OpenSearchRequest(
        "DELETE",
        path,
        Map.of(),
        null
    );
  }

  public String method() {
    return method;
  }

  public String path() {
    return path;
  }

  public Map<String, String> queryParameters() {
    return queryParameters;
  }

  public String body() {
    return body;
  }
}