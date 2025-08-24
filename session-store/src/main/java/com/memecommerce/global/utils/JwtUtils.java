package com.memecommerce.global.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import org.json.JSONObject;

public final class JwtUtils {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private JwtUtils() {}

  /** JWT payload(Json) 노드 반환 (검증 X, 파싱만) */
  public static Optional<JsonNode> payload(String jwt) {
    if (jwt == null) return Optional.empty();
    String[] parts = jwt.split("\\.");
    if (parts.length < 2) return Optional.empty();
    try {
      byte[] bytes = Base64.getUrlDecoder().decode(pad(parts[1]));
      return Optional.of(MAPPER.readTree(new String(bytes, StandardCharsets.UTF_8)));
    } catch (Exception e) {
      return Optional.empty();
    }
  }

  /** 임의 클레임을 원하는 타입으로 */
  public static <T> Optional<T> getClaim(String jwt, String name, Class<T> type) {
    return payload(jwt).map(p -> {
      JsonNode n = p.get(name);
      if (n == null || n.isNull()) return null;
      try {
        return MAPPER.convertValue(n, type);
      } catch (IllegalArgumentException e) {
        return null;
      }
    });
  }

  /** sub 편의 메서드 */
  public static String getSub(String jwt) {
    return getClaim(jwt, "sub", String.class).orElse("unknown-sub");
  }

  /** email 편의 메서드 */
  public static Optional<String> getEmail(String jwt) {
    return getClaim(jwt, "email", String.class);
  }

  /** exp(Unix epoch seconds) → Instant */
  public static Optional<Instant> getExpiresAt(String jwt) {
    return getClaim(jwt, "exp", Long.class).map(Instant::ofEpochSecond);
  }

  /** Base64URL 패딩 보정 */
  private static String pad(String base64Url) {
    int m = base64Url.length() % 4;
    if (m == 2) return base64Url + "==";
    if (m == 3) return base64Url + "=";
    if (m == 1) throw new IllegalArgumentException("Invalid base64url");
    return base64Url;
  }

  public static String getSubFromAccess(String accessToken) {
    try {
      JSONObject payload = parseJwtPayload(accessToken);
      // 안전하게: access 토큰인지 확인
      if (!"access".equalsIgnoreCase(payload.optString("token_use", ""))) {
        return null;
      }
      return payload.optString("sub", null);
    } catch (Exception e) {
      return null;
    }
  }

  /** JWT payload(Base64URL) → JSONObject */
  private static JSONObject parseJwtPayload(String jwt) {
    if (jwt == null) throw new IllegalArgumentException("jwt is null");
    String[] parts = jwt.split("\\.");
    if (parts.length < 2) throw new IllegalArgumentException("invalid JWT");
    String payloadJson = new String(base64UrlDecode(parts[1]), java.nio.charset.StandardCharsets.UTF_8);
    return new JSONObject(payloadJson);
  }

  private static byte[] base64UrlDecode(String s) {
    // 패딩 보정: 길이를 4의 배수로
    int pad = (4 - (s.length() % 4)) % 4;
    String padded = s + "====".substring(0, pad);
    return java.util.Base64.getUrlDecoder().decode(padded);
  }
}
