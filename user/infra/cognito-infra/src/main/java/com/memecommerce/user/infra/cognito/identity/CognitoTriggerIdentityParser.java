package com.memecommerce.user.infra.cognito.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.user.port.cognito.identity.CognitoIdentityProviderNameParser;

public final class CognitoTriggerIdentityParser
    implements CognitoIdentityProviderNameParser {

  private final ObjectMapper objectMapper;

  public CognitoTriggerIdentityParser(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public String extractProviderNameOrNull(String identitiesJson) {
    JsonNode root = readTreeOrNull(identitiesJson);
    if (root == null || !root.isArray() || root.isEmpty()) {
      return null;
    }

    for (JsonNode node : root) {
      if (isTrue(node.get("primary"))) {
        String providerName = textOrNull(node.get("providerName"));
        if (providerName != null) {
          return providerName;
        }
      }
    }

    return textOrNull(root.get(0).get("providerName"));
  }


  private JsonNode readTreeOrNull(String json) {
    if (json == null || json.isBlank()) {
      return null;
    }
    try {
      return objectMapper.readTree(json);
    } catch (Exception e) {
      return null;
    }
  }

  private static String textOrNull(JsonNode node) {
    if (node == null || node.isNull()) {
      return null;
    }
    String value = node.asText(null);
    if (value == null) {
      return null;
    }
    value = value.trim();
    return value.isEmpty() ? null : value;
  }

  private static boolean isTrue(JsonNode node) {
    if (node == null || node.isNull()) {
      return false;
    }
    if (node.isBoolean()) {
      return node.booleanValue();
    }
    return node.isTextual() && "true".equalsIgnoreCase(node.textValue());
  }
}
