package com.memecommerce.payment.infra.toss.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;

/**
 * Toss Payments HTTP 클라이언트(경량).
 *
 * - Confirm: POST /v1/payments/confirm
 * - Cancel : POST /v1/payments/{paymentKey}/cancel
 *
 * 반환값은 응답 JSON(ObjectNode)에 _httpStatus 필드(정수)를 추가해 전달합니다.
 * 2xx가 아니면 예외를 던지지 않고 그대로 JSON을 반환하므로 사용 측에서 상태코드 판별이 가능합니다.
 *
 * 사용 예)
 *   var client = new TossPaymentsClient(baseUrl, secretKey, Duration.ofSeconds(5));
 *   ObjectNode r = client.confirm(paymentKey, orderId, amount);
 *   int status = r.path("_httpStatus").asInt();
 *   if (status / 100 == 2) { ... } else { ... }
 */
public final class TossPaymentsClient {

  private static final ObjectMapper M = new ObjectMapper();

  private final HttpClient http;
  private final String baseUrl;   // e.g., https://api.tosspayments.com
  private final String secretKey; // Basic Auth secret
  private final Duration timeout; // per-request timeout

  public TossPaymentsClient(String baseUrl, String secretKey, Duration timeout) {
    this.baseUrl = Objects.requireNonNullElse(baseUrl, "https://api.tosspayments.com");
    this.secretKey = Objects.requireNonNull(secretKey, "secretKey");
    this.timeout = Objects.requireNonNullElse(timeout, Duration.ofSeconds(8));
    this.http = HttpClient.newBuilder()
        .connectTimeout(this.timeout)
        .build();
  }

  /** POST /v1/payments/confirm */
  public ObjectNode confirm(String paymentKey, String orderId, long amount)
      throws Exception {
    if (isBlank(paymentKey))
      throw new IllegalArgumentException("paymentKey must not be blank");
    if (isBlank(orderId))
      throw new IllegalArgumentException("orderId must not be blank");
    if (amount <= 0)
      throw new IllegalArgumentException("amount must be > 0");

    ObjectNode req = M.createObjectNode()
        .put("paymentKey", paymentKey)
        .put("orderId", orderId)
        .put("amount", amount);

    HttpRequest httpReq = HttpRequest.newBuilder()
        .uri(URI.create(baseUrl + "/v1/payments/confirm"))
        .timeout(timeout)
        .header("Authorization", "Basic " + basicAuth(secretKey))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(req.toString()))
        .build();

    return sendAndParse(httpReq);
  }

  /** POST /v1/payments/{paymentKey}/cancel */
  public ObjectNode cancel(String paymentKey, long cancelAmount, String cancelReason)
      throws Exception {
    if (isBlank(paymentKey))
      throw new IllegalArgumentException("paymentKey must not be blank");
    if (cancelAmount <= 0)
      throw new IllegalArgumentException("cancelAmount must be > 0");
    if (isBlank(cancelReason))
      throw new IllegalArgumentException("cancelReason must not be blank");

    ObjectNode req = M.createObjectNode()
        .put("cancelReason", cancelReason)
        .put("cancelAmount", cancelAmount);

    HttpRequest httpReq = HttpRequest.newBuilder()
        .uri(URI.create(baseUrl + "/v1/payments/" + urlPath(paymentKey) + "/cancel"))
        .timeout(timeout)
        .header("Authorization", "Basic " + basicAuth(secretKey))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(req.toString()))
        .build();

    return sendAndParse(httpReq);
  }

  private ObjectNode sendAndParse(HttpRequest req) throws Exception {
    HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
    ObjectNode out = parseOrEmpty(resp.body());
    out.put("_httpStatus", resp.statusCode());
    return out;
  }

  private static ObjectNode parseOrEmpty(String raw) {
    try {
      if (raw == null || raw.isBlank()) return M.createObjectNode();
      return (ObjectNode) M.readTree(raw);
    } catch (Exception e) {
      // 파싱 실패 시 raw를 그대로 담아 반환(운영화면/로그 확인 용이)
      ObjectNode n = M.createObjectNode();
      n.put("_raw", raw == null ? "" : raw);
      n.put("_parseError", e.getClass().getSimpleName() + ": " + e.getMessage());
      return n;
    }
  }

  private static String basicAuth(String secret) {
    // "SECRET_KEY:" 형태로 인코딩
    String token = secret + ":";
    return Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
  }

  private static String urlPath(String s) { return s; }
  private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
