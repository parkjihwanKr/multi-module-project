package com.memecommerce.platform.lambda.http.response;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record GatewayHttpResponse(
    int status, Map<String, String> headers, String body, List<String> cookies) {

  private static final String HEADER_LOCATION = "Location";
  private static final String HEADER_CACHE_CONTROL = "Cache-Control";
  private static final String HEADER_PRAGMA = "Pragma";
  private static final String HEADER_ACCESS_CONTROL_ALLOW_ORIGIN = "Access-Control-Allow-Origin";
  private static final String HEADER_ACCESS_CONTROL_ALLOW_CREDENTIALS =
      "Access-Control-Allow-Credentials";
  private static final String HEADER_ACCESS_CONTROL_ALLOW_METHODS = "Access-Control-Allow-Methods";
  private static final String HEADER_ACCESS_CONTROL_ALLOW_HEADERS = "Access-Control-Allow-Headers";

  private static final String VALUE_NO_STORE = "no-store";
  private static final String VALUE_NO_CACHE = "no-cache";
  private static final String VALUE_ALLOW_CREDENTIALS = "true";

  public GatewayHttpResponse(int status, Map<String, String> headers, String body) {
    this(status, headers, body == null ? "" : body, List.of());
  }

  public GatewayHttpResponse {
    headers = headers == null ? Map.of() : Map.copyOf(headers);
    body = body == null ? "" : body;
    cookies = cookies == null ? List.of() : List.copyOf(cookies);
  }

  public static GatewayHttpResponse of(int status, Map<String, String> headers, String body) {
    return new GatewayHttpResponse(status, headers, body, List.of());
  }

  public static GatewayHttpResponse redirect(String location, int status) {
    if (location == null || location.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "리다이렉트 주소는 필수입니다.");
    }

    Map<String, String> headers = new HashMap<>();
    headers.put(HEADER_LOCATION, location);
    headers.put(HEADER_CACHE_CONTROL, VALUE_NO_STORE);
    headers.put(HEADER_PRAGMA, VALUE_NO_CACHE);

    return new GatewayHttpResponse(status, Map.copyOf(headers), "", List.of());
  }

  public static GatewayHttpResponse noContent() {
    return new GatewayHttpResponse(204, Map.of(), "", List.of());
  }

  public static GatewayHttpResponse noContentWithCreds() {
    return noContent()
        .withHeader(HEADER_ACCESS_CONTROL_ALLOW_CREDENTIALS, VALUE_ALLOW_CREDENTIALS)
        .withHeader(HEADER_ACCESS_CONTROL_ALLOW_METHODS, "GET,POST,PATCH,DELETE,OPTIONS")
        .withHeader(
            HEADER_ACCESS_CONTROL_ALLOW_HEADERS, "Content-Type,Authorization,Idempotency-Key");
  }

  public GatewayHttpResponse withCookie(String setCookie) {
    if (setCookie == null || setCookie.isBlank()) {
      return this;
    }

    List<String> next = new ArrayList<>(cookies);
    next.add(setCookie);

    return new GatewayHttpResponse(status, headers, body, List.copyOf(next));
  }

  public GatewayHttpResponse withCookies(List<String> setCookies) {
    if (setCookies == null || setCookies.isEmpty()) {
      return this;
    }

    List<String> next = new ArrayList<>(cookies);
    for (String setCookie : setCookies) {
      if (setCookie != null && !setCookie.isBlank()) {
        next.add(setCookie);
      }
    }

    return new GatewayHttpResponse(status, headers, body, List.copyOf(next));
  }

  public GatewayHttpResponse withHeader(String name, String value) {
    if (name == null || name.isBlank() || value == null) {
      return this;
    }

    Map<String, String> next = new HashMap<>(headers);
    next.put(name, value);

    return new GatewayHttpResponse(status, Map.copyOf(next), body, cookies);
  }

  public GatewayHttpResponse withHeader(Map<String, String> additionalHeaders) {
    if (additionalHeaders == null || additionalHeaders.isEmpty()) {
      return this;
    }

    Map<String, String> next = new HashMap<>(headers);
    for (Map.Entry<String, String> entry : additionalHeaders.entrySet()) {
      String name = entry.getKey();
      String value = entry.getValue();

      if (name != null && !name.isBlank() && value != null) {
        next.put(name, value);
      }
    }

    return new GatewayHttpResponse(status, Map.copyOf(next), body, cookies);
  }

  public GatewayHttpResponse withAllowOrigin(String origin) {
    if (origin == null || origin.isBlank()) {
      return this;
    }

    return withHeader(HEADER_ACCESS_CONTROL_ALLOW_ORIGIN, origin);
  }
}
