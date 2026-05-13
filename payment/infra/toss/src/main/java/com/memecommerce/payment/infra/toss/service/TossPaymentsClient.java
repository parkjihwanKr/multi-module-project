package com.memecommerce.payment.infra.toss.service;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.payment.infra.constants.TossPaymentsConstants;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.core.text.Texts;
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

  // Í≥µÌÜµ ?©ÌÜ†Î¶?Í∏∞Î∞ò ObjectMapper ?¨ÏÇ¨??(thread-safe)
  private static final ObjectMapper OM = JsonMapperFactory.defaultAddUnknownProperties();

  private final HttpClient http;
  private final String baseUrl;
  private final String secretKey;
  private final Duration timeout;

  public TossPaymentsClient(String baseUrl, String secretKey, Duration timeout) {
    this.baseUrl = Texts.isBlank(baseUrl) ? TossPaymentsConstants.DEFAULT_BASE_URL : baseUrl;
    this.secretKey = Objects.requireNonNull(secretKey, "secretKey");
    this.timeout = Objects.requireNonNullElse(timeout, Duration.ofSeconds(8));
    this.http = HttpClient.newBuilder().connectTimeout(this.timeout).build();
  }

  public ObjectNode confirm(String paymentKey, String orderId, long amount) throws Exception {
    if (Texts.isBlank(paymentKey))
      throw new IllegalArgumentException("paymentKey must not be blank");
    if (Texts.isBlank(orderId))
      throw new IllegalArgumentException("orderId must not be blank");
    if (amount <= 0)
      throw new IllegalArgumentException("amount must be > 0");

    ObjectNode req = OM.createObjectNode()
        .put("paymentKey", paymentKey)
        .put("orderId", orderId)
        .put("amount", amount);

    HttpRequest httpReq = baseRequest(TossPaymentsConstants.PATH_CONFIRM, null)
        .POST(HttpRequest.BodyPublishers.ofString(req.toString()))
        .build();

    return sendAndParse(httpReq);
  }

  /** Í∏∞Ï°¥ ?úÍ∑∏?àÏ≤ò ?†Ï? */
  public ObjectNode cancel(String paymentKey, long cancelAmount, String cancelReason) throws Exception {
    return cancel(paymentKey, cancelAmount, cancelReason, null);
  }

  /** Í∞úÏÑ†: Idempotency-Key ÏßÄ??*/
  public ObjectNode cancel(
      String paymentKey, long cancelAmount, String cancelReason, String idempotencyKey
  ) throws Exception {

    if (Texts.isBlank(paymentKey)) throw new IllegalArgumentException("paymentKey must not be blank");
    if (cancelAmount <= 0) throw new IllegalArgumentException("cancelAmount must be > 0");
    if (Texts.isBlank(cancelReason)) throw new IllegalArgumentException("cancelReason must not be blank");

    ObjectNode req = OM.createObjectNode()
        .put("cancelReason", cancelReason)
        .put("cancelAmount", cancelAmount);

    String path = String.format(TossPaymentsConstants.PATH_CANCEL_FMT, urlEncodePath(paymentKey));

    HttpRequest httpReq = baseRequest(path, idempotencyKey)
        .POST(HttpRequest.BodyPublishers.ofString(req.toString()))
        .build();

    return sendAndParse(httpReq);
  }

  private HttpRequest.Builder baseRequest(String path, String idempotencyKey) {
    HttpRequest.Builder b = HttpRequest.newBuilder()
        .uri(URI.create(baseUrl + path))
        .timeout(timeout)
        .header(TossPaymentsConstants.HEADER_AUTHORIZATION, "Basic " + basicAuth(secretKey))
        .header(TossPaymentsConstants.HEADER_CONTENT_TYPE, TossPaymentsConstants.CONTENT_TYPE_JSON);

    if (!Texts.isBlank(idempotencyKey)) {
      b.header(TossPaymentsConstants.HEADER_IDEMPOTENCY_KEY, idempotencyKey);
    }
    return b;
  }

  private ObjectNode sendAndParse(HttpRequest req) throws Exception {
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
      n.put(TossPaymentsConstants.META_PARSE_ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
      return n;
    }
  }

  private static String basicAuth(String secretKey) {
    String token = secretKey + ":";
    return Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
  }

  private static String urlEncodePath(String raw) {
    // paymentKey??Î≥¥ÌÜµ ?àÏ†Ñ?òÏ?Îß? path ?∏Í∑∏Î®ºÌä∏Î°??§Ïñ¥Í∞ÄÎØÄÎ°?ÏµúÏÜå?úÏùò ?∏ÏΩî??Ï≤òÎ¶¨
    return URLEncoder.encode(raw, StandardCharsets.UTF_8);
  }
}
