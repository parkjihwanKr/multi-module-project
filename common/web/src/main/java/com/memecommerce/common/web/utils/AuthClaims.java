package com.memecommerce.common.web.utils;

import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class AuthClaims {

  private static final String SUB = "sub";
  private static final String ROLE = "https://baegobiseu.com/claims:role";
  private static final String FALLBACK_ROLE = "role";
  private static final String AUTHORIZATION = "Authorization";
  private static final String BEARER_PREFIX = "Bearer ";
  private static final String TOKEN_USE = "token_use";
  private static final String ACCESS = "access";

  private AuthClaims() {}

  public static String extractSub(GatewayHttpRequest req) {
    if (req == null) return null;

    String claimSub = claimAsString(req.claims(), SUB);
    if (claimSub != null) return claimSub;

    return accessTokenClaim(req, SUB);
  }

  public static String extractRole(GatewayHttpRequest req) {
    if (req == null) return null;

    String namespacedRole = claimAsString(req.claims(), ROLE);
    if (namespacedRole != null) return namespacedRole;

    String fallbackRole = claimAsString(req.claims(), FALLBACK_ROLE);
    if (fallbackRole != null) return fallbackRole;

    String tokenRole = accessTokenClaim(req, ROLE);
    if (tokenRole != null) return tokenRole;

    return accessTokenClaim(req, FALLBACK_ROLE);
  }

  private static String accessTokenClaim(GatewayHttpRequest req, String claimName) {
    return bearerToken(req)
        .flatMap(token -> JwtUtils.payload(token)
            .filter(AuthClaims::isAccessToken)
            .map(payload -> payload.path(claimName).asText(null))
            .filter(value -> value != null && !value.isBlank()))
        .orElse(null);
  }

  private static boolean isAccessToken(JsonNode payload) {
    return ACCESS.equalsIgnoreCase(payload.path(TOKEN_USE).asText(null));
  }

  private static Optional<String> bearerToken(GatewayHttpRequest req) {
    String authorization = header(req.headers(), AUTHORIZATION);
    if (authorization == null || !authorization.regionMatches(
        true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
      return Optional.empty();
    }

    String token = authorization.substring(BEARER_PREFIX.length()).trim();
    return token.isEmpty() ? Optional.empty() : Optional.of(token);
  }

  private static String header(Map<String, String> headers, String name) {
    if (headers == null || headers.isEmpty()) return null;

    String direct = headers.get(name);
    if (direct != null) return direct;

    String target = name.toLowerCase(Locale.ROOT);
    for (Map.Entry<String, String> entry : headers.entrySet()) {
      if (entry.getKey() != null && entry.getKey().toLowerCase(Locale.ROOT).equals(target)) {
        return entry.getValue();
      }
    }
    return null;
  }

  private static String claimAsString(Map<String, Object> claims, String key) {
    if (claims == null || claims.isEmpty()) return null;
    Object value = claims.get(key);
    if (value == null) return null;

    String text = String.valueOf(value).trim();
    return text.isEmpty() ? null : text;
  }
}
