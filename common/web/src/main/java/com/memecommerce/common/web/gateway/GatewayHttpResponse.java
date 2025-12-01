package com.memecommerce.common.web.gateway;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record GatewayHttpResponse(int status, Map<String,String> headers, String body, List<String> cookies) {

  // 기존 생성 패턴과의 호환을 위해 오버로드 제공
  public GatewayHttpResponse(int status, Map<String,String> headers, String body) {
    this(status, headers, body, Collections.emptyList());
  }

  public static GatewayHttpResponse of(int status, Map<String,String> headers, String body) {
    return new GatewayHttpResponse(status, headers, (body == null ? "" : body), Collections.emptyList());
  }

  public static GatewayHttpResponse json(int status, Map<String,String> headers, String json) {
    return new GatewayHttpResponse(status, headers, (json == null ? "" : json), Collections.emptyList());
  }

  // CORS
  public static Map<String,String> defaultCors() {
    Map<String,String> h = new HashMap<>();
    h.put("Access-Control-Allow-Origin", "https://dev.baegobiseu.com");
    h.put("Access-Control-Allow-Headers", "Authorization,Content-Type");
    h.put("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,PATCH,OPTIONS");
    h.put("Access-Control-Allow-Credentials", "true");
    return h;
  }

  public static Map<String,String> defaultCorsJson() {
    Map<String,String> h = new HashMap<>(defaultCors());
    h.put("Content-Type", "application/json; charset=utf-8");
    return h;
  }

  public static Map<String,String> defaultCorsCreds() {
    Map<String,String> h = new HashMap<>(defaultCors());
    h.put("Access-Control-Allow-Credentials", "true");
    return h;
  }

  public static Map<String,String> defaultCorsJsonWithCreds() {
    Map<String,String> h = new HashMap<>(defaultCorsCreds());
    h.put("Content-Type", "application/json; charset=utf-8");
    return h;
  }

  // 공용 응답
  public static GatewayHttpResponse noContent() {
    return of(204, defaultCors(), "");
  }

  public static GatewayHttpResponse noContentWithCreds() {
    return of(204, defaultCorsCreds(), "");
  }

  public static GatewayHttpResponse jsonOk(String body) {
    return json(200, defaultCorsJson(), body);
  }

  public static GatewayHttpResponse jsonOkWithCreds(String body) {
    return json(200, defaultCorsJsonWithCreds(), body);
  }

  public static GatewayHttpResponse jsonRedirectWithCreds(String location, int status) {
    return jsonRedirectWithCreds(
        location, status, Map.of("ok", true, "redirect", location));
  }

  public static GatewayHttpResponse jsonRedirectWithCreds(
      String location, int status, Object payload) {
    Map<String, String> h = new HashMap<>(defaultCorsJsonWithCreds());
    h.put("Location", location);
    h.put("Cache-Control", "no-store");
    return json(status, h, toJson(payload));
  }

  public static GatewayHttpResponse redirect(String location, int status) {
    Map<String, String> h = new HashMap<>(defaultCors());
    h.put("Location", location);
    h.put("Cache-Control", "no-store");
    return of(status, h, "");
  }

  public static GatewayHttpResponse jsonError(int status, String error, String message) {
    Map<String,Object> payload = Map.of(
        "ok", false, "error", (error == null ? "" : error), "message", (message == null ? "" : message)
    );
    return json(status, defaultCorsJson(), toJson(payload));
  }

  // Cookies
  /** 새 쿠키 목록으로 교체 */
  public GatewayHttpResponse withCookies(List<String> setCookies) {
    return new GatewayHttpResponse(this.status, this.headers, this.body,
        setCookies == null ? Collections.emptyList() : List.copyOf(setCookies));
  }
  /** 쿠키 하나 추가 */
  public GatewayHttpResponse withCookie(String setCookie) {
    List<String> next = new ArrayList<>(this.cookies == null ? List.of() : this.cookies);
    if (setCookie != null && !setCookie.isBlank()) next.add(setCookie);
    return new GatewayHttpResponse(this.status, this.headers, this.body, List.copyOf(next));
  }

  public GatewayHttpResponse withHeader(String headerName, String headerValue) {
    Map<String,String> merged = new HashMap<>(this.headers == null ? Map.of() : this.headers);
    if (headerName != null && headerValue != null) merged.put(headerName, headerValue);
    return new GatewayHttpResponse(this.status, merged, this.body, this.cookies);
  }

  public GatewayHttpResponse withHeader(Map<String,String> headers) {
    Map<String,String> merged = new HashMap<>(this.headers == null ? Map.of() : this.headers);
    if (headers != null) merged.putAll(headers);
    return new GatewayHttpResponse(this.status, merged, this.body, this.cookies);
  }

  // JSON 직렬화
  private static final ObjectMapper MAPPER = new ObjectMapper()
      .findAndRegisterModules()
      .configure(
          SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

  public static String toJson(Object o) {
    try { return MAPPER.writeValueAsString(o); }
    catch (JsonProcessingException e) { return "{\"ok\":false,\"error\":\"JsonError\"}"; }
  }
}
