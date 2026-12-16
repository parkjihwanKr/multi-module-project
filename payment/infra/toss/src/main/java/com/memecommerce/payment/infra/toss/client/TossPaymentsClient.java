package com.memecommerce.payment.infra.toss.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;

public final class TossPaymentsClient {
  private static final ObjectMapper OM = JsonMapperFactory.externalApiMapper();
  private final HttpClient http;
  private final String baseUrl;
  private final String secretKey;
  private final Duration timeout;

  public TossPaymentsClient(String baseUrl, String secretKey, Duration timeout) {
    this.baseUrl = isBlank(baseUrl) ? TossPaymentsConstants.DEFAULT_BASE_URL : baseUrl;
    this.secretKey = Objects.requireNonNull(secretKey, "secretKey");
    this.timeout = Objects.requireNonNullElse(timeout, Duration.ofSeconds(8));
    this.http = HttpClient.newBuilder().connectTimeout(this.timeout).build();
  }

  public ObjectNode confirm(String paymentKey, String orderId, long amount) throws Exception {
    return confirm(paymentKey, orderId, amount, null);
  }

  public ObjectNode confirm(
      String paymentKey, String orderId, long amount, String idempotencyKey) throws Exception {
    if (isBlank(paymentKey)) throw new IllegalArgumentException("paymentKey(은)는 공란일 수 없습니다.");
    if (isBlank(orderId)) throw new IllegalArgumentException("orderId(은)는 공란일 수 없습니다.");
    if (amount <= 0) throw new IllegalArgumentException("amount 0보다 커야합니다.");

    ObjectNode req =
        OM.createObjectNode()
            .put("paymentKey", paymentKey)
            .put("orderId", orderId)
            .put("amount", amount);

    HttpRequest httpReq =
        baseRequest(TossPaymentsConstants.PATH_CONFIRM, idempotencyKey)
            .POST(HttpRequest.BodyPublishers.ofString(req.toString()))
            .build();

    return sendAndParse(httpReq);
  }

  public ObjectNode lookup(String paymentKey) throws Exception {
    if (isBlank(paymentKey)) throw new IllegalArgumentException("paymentKey must not be blank");
    HttpRequest req =
        baseRequest(
                String.format(TossPaymentsConstants.PATH_LOOKUP_FMT, urlEncodePath(paymentKey)),
                null)
            .GET()
            .build();
    return sendAndParse(req);
  }

  public ObjectNode cancel(String paymentKey, long cancelAmount, String cancelReason)
      throws Exception {
    return cancel(paymentKey, cancelAmount, cancelReason, null);
  }

  /** IdempotencyKey를 선택적으로 들고 있는 TossPayment는 취소 가능하다.*/
  public ObjectNode cancel(
      String paymentKey, long cancelAmount, String cancelReason, String idempotencyKey)
      throws Exception {

    if (isBlank(paymentKey)) throw new IllegalArgumentException("paymentKey must not be blank");
    if (cancelAmount <= 0) throw new IllegalArgumentException("cancelAmount must be > 0");
    if (isBlank(cancelReason)) throw new IllegalArgumentException("cancelReason must not be blank");

    ObjectNode req =
        OM.createObjectNode().put("cancelReason", cancelReason).put("cancelAmount", cancelAmount);

    String path = String.format(TossPaymentsConstants.PATH_CANCEL_FMT, urlEncodePath(paymentKey));

    HttpRequest httpReq =
        baseRequest(path, idempotencyKey)
            .POST(HttpRequest.BodyPublishers.ofString(req.toString()))
            .build();

    return sendAndParse(httpReq);
  }

  private HttpRequest.Builder baseRequest(String path, String idempotencyKey) {
    HttpRequest.Builder b =
        HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + path))
            .timeout(timeout)
            .header(TossPaymentsConstants.HEADER_AUTHORIZATION, "Basic " + basicAuth(secretKey))
            .header(
                TossPaymentsConstants.HEADER_CONTENT_TYPE, TossPaymentsConstants.CONTENT_TYPE_JSON);

    if (!isBlank(idempotencyKey)) {
      b.header(TossPaymentsConstants.HEADER_IDEMPOTENCY_KEY, idempotencyKey);
    }
    return b;
  }

  private ObjectNode sendAndParse(HttpRequest req) throws Exception {
    com.memecommerce.common.contract.retry.ExecutionBudget.requireCall(timeout.toMillis() + 500);
    HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
    ObjectNode out = parseOrMeta(resp.body());
    out.put(TossPaymentsConstants.META_HTTP_STATUS, resp.statusCode());
    return out;
  }

  private static ObjectNode parseOrMeta(String raw) {
    try {
      if (raw == null || raw.isBlank()) return OM.createObjectNode();
      return (ObjectNode) OM.readTree(raw);
    } catch (Exception e) {
      ObjectNode n = OM.createObjectNode();
      n.put(TossPaymentsConstants.META_RAW, raw == null ? "" : raw);
      n.put(
          TossPaymentsConstants.META_PARSE_ERROR,
          e.getClass().getSimpleName() + ": " + e.getMessage());
      return n;
    }
  }

  private static String basicAuth(String secretKey) {
    String token = secretKey + ":";
    return Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
  }

  private static String urlEncodePath(String raw) {
    return URLEncoder.encode(raw, StandardCharsets.UTF_8);
  }

  public static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
