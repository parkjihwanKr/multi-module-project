package com.memecommerce.common.response;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ApiResponses {
  private ApiResponses() {}

  // 공통 헤더 (CORS/JSON). 필요 시 환경변수로 도메인 넣어서 Allow-Origin 고정 추천
  public static Map<String, String> defaultHeaders() {
    Map<String, String> h = new HashMap<>();
    h.put("Content-Type", "application/json");
    h.put("Access-Control-Allow-Origin", "*"); // prod에서는 정확한 origin으로 제한 권장
    h.put("Access-Control-Allow-Credentials", "true");
    return h;
  }

  // 성공
  public static APIGatewayV2HTTPResponse okJson(String jsonBody) {
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(200)
        .withHeaders(defaultHeaders())
        .withBody(jsonBody)
        .build();
  }

  public static APIGatewayV2HTTPResponse noContent() {
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(204)
        .withHeaders(defaultHeaders())
        .build();
  }

  public static APIGatewayV2HTTPResponse noContentWithCookie(
      List<String> deleteCookies){
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(204)
        .withCookies(deleteCookies)
        .build();
  }

  // RFC 7807 problem+json 기본 바디
  private static String problem(String type, String title, int status, String detail, String instance) {
    // 간단 문자열 좌우 이스케이프
    detail = detail == null ? "" : detail.replace("\"","\\\"");
    instance = instance == null ? "" : instance.replace("\"","\\\"");
    return """
        {"type":"%s","title":"%s","status":%d,"detail":"%s","instance":"%s"}
        """.formatted(type, title, status, detail, instance);
  }

  // 표준 에러 메이커
  private static APIGatewayV2HTTPResponse problemResponse(int status, String title, String detail) {
    Map<String,String> h = new HashMap<>(defaultHeaders());
    h.put("Content-Type", "application/problem+json");
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(status)
        .withHeaders(h)
        .withBody(problem("about:blank", title, status, detail, null))
        .build();
  }

  public static APIGatewayV2HTTPResponse badRequest(String detail) {
    return problemResponse(400, "Bad Request", detail);
  }
  public static APIGatewayV2HTTPResponse unauthorized(String detail) {
    return problemResponse(401, "Unauthorized", detail);
  }
  public static APIGatewayV2HTTPResponse forbidden(String detail) {
    return problemResponse(403, "Forbidden", detail);
  }
  public static APIGatewayV2HTTPResponse notFound(String detail) {
    return problemResponse(404, "Not Found", detail);
  }
  public static APIGatewayV2HTTPResponse serverError(String detail) {
    // 운영에서는 내부 스택을 detail에 싣지 말 것
    return problemResponse(500, "Internal Server Error", detail);
  }

  // 쿠키 포함 성공/에러 (cookies 필드 지원)
  public static APIGatewayV2HTTPResponse redirect302(String location, List<String> cookies) {
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(302)
        .withHeaders(Map.of("Location", location))
        .withCookies(cookies == null ? List.of() : cookies)
        .build();
  }
  public static APIGatewayV2HTTPResponse okJsonWithCookies(String jsonBody, List<String> cookies) {
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(200)
        .withHeaders(defaultHeaders())
        .withBody(jsonBody)
        .withCookies(cookies == null ? List.of() : cookies)
        .build();
  }

  public static APIGatewayV2HTTPResponse serverErrorWithDetails(
      String contentType, String applicationJson, String errorMessage){
    return APIGatewayV2HTTPResponse.builder()
        .withStatusCode(500)
        .withHeaders(
            Map.of(contentType, applicationJson))
        .withBody(
            "{\"error\":\"" + errorMessage
                .replace("\"","\\\"") + "\"}")
        .build();
  }
}
