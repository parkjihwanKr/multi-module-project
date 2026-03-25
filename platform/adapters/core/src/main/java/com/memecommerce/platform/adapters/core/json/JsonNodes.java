package com.memecommerce.platform.adapters.core.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.OffsetDateTime;

public final class JsonNodes {
  private JsonNodes() {}

  public static String text(ObjectNode obj, String field) {
    if (obj == null || field == null) return "";
    JsonNode n = obj.get(field);
    return (n == null || n.isNull()) ? "" : n.asText("");
  }

  public static Long longOrNull(ObjectNode obj, String field) {
    if (obj == null || field == null) return null;
    JsonNode n = obj.get(field);
    if (n == null || n.isNull() || !n.isNumber()) return null;
    return n.asLong();
  }

  public static int intOrDefault(ObjectNode obj, String field, int defaultValue) {
    if (obj == null || field == null) return defaultValue;
    JsonNode n = obj.get(field);
    if (n == null || n.isNull() || !n.isNumber()) return defaultValue;
    return n.asInt(defaultValue);
  }

  public static JsonNode path(JsonNode node, String field) {
    if (node == null || field == null) return null;
    return node.path(field);
  }

  public static JsonNode lastArrayElement(JsonNode arrayNode) {
    if (arrayNode == null || !arrayNode.isArray() || arrayNode.size() == 0) return null;
    return arrayNode.get(arrayNode.size() - 1);
  }

  public static OffsetDateTime offsetDateTimeOrNull(String text) {
    if (text == null || text.isBlank()) return null;
    try {
      return OffsetDateTime.parse(text);
    } catch (Exception e) {
      return null;
    }
  }

  public static OffsetDateTime offsetDateTimeOrNull(JsonNode node) {
    if (node == null || node.isNull()) return null;
    return offsetDateTimeOrNull(node.asText(null));
  }
}
