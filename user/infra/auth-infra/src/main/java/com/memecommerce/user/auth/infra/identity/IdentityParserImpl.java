package com.memecommerce.user.auth.infra.identity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.web.utils.JwtUtils;
import com.memecommerce.user.port.auth.identity.IdentityParser;

public class IdentityParserImpl implements IdentityParser {

  @Override
  public String extractProviderNameOrNull(String identitiesJson) {
    if (identitiesJson == null || identitiesJson.isBlank()) return null;

    JsonNode root = readTreeOrNull(identitiesJson);
    if (root == null || !root.isArray() || root.isEmpty()) return null;

    // 1) primary=true 우선
    for (JsonNode n : root) {
      if (isTrue(n.get("primary"))) {
        String p = textOrNull(n.get("providerName"));
        if (p != null) return p;
      }
    }

    // 2) fallback: 첫 번째 원소
    return textOrNull(root.get(0).get("providerName"));
  }

  @Override
  public String extractSub(String token) {
    if (token == null || token.isBlank()) return null;
    return JwtUtils.getSub(token);
  }

  @Override
  public String extractSubFromAccessToken(String accessToken) {
    if (accessToken == null || accessToken.isBlank()) return null;
    return JwtUtils.getSubFromAccess(accessToken);
  }

  private static String textOrNull(JsonNode n) {
    if (n == null || n.isNull()) return null;
    String s = n.asText(null);
    if (s == null) return null;
    s = s.trim();
    return s.isEmpty() ? null : s;
  }

  // 기본 여부(primary)가 불리언 또는 "true"/"false" 문자열로 오는 경우 방어
  private static boolean isTrue(JsonNode n) {
    if (n == null || n.isNull()) return false;
    if (n.isBoolean()) return n.booleanValue();
    if (n.isTextual()) return "true".equalsIgnoreCase(n.textValue());
    return false;
  }

  public static JsonNode readTreeOrNull(String json) {
    if (json == null || json.isBlank()) return null;
    try {
      ObjectMapper OM = defaultMapper();
      return OM.readTree(json);
    } catch (Exception e) {
      return null;
    }
  }

  private static ObjectMapper defaultMapper(){
    return JsonMapper.builder()
        .serializationInclusion(JsonInclude.Include.NON_NULL)
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .build()
        .registerModule(new JavaTimeModule());
  }
}
