package com.memecommerce.platform.jwt;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * JWT 유틸 (검증 없이 파싱만 수행).
 * Jackson의 JsonMapper 하나만 사용해 Object 모델을 일관되게 유지합니다.
 */
public final class JwtUtils {

  // Jackson 단일 매퍼 (ObjectMapper 대신 JsonMapper로 통일)
  private static final JsonMapper MAPPER = JsonMapper.builder().build();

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
  public static <T> Optional<T> getClaim(String jwt, String name, Class<T> clazz) {
    return payload(jwt).map(p -> {
      JsonNode n = p.get(name);
      if (n == null || n.isNull()) return null;
      try {
        return MAPPER.convertValue(n, clazz);
      } catch (IllegalArgumentException e) {
        return null;
      }
    });
  }

  /** sub 편의 메서드 (없으면 "unknown-sub") */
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
    if (m == 1) throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "Base64URL 형식이 올바르지 않습니다.");
    return base64Url;
  }

  /** Access Token에서 sub 추출 (token_use == "access" 인지 확인) */
  public static String getSubFromAccess(String accessToken) {
    try {
      return payload(accessToken)
          .filter(p -> "access".equalsIgnoreCase(p.path("token_use").asText()))
          .map(p -> p.path("sub").asText(null))
          .orElse(null);
    } catch (Exception e) {
      return null;
    }
  }
}
