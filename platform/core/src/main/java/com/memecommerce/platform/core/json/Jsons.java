package com.memecommerce.platform.core.json;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;

public final class Jsons {
  private Jsons() {}

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final TypeReference<Map<String, Object>> MAP_REF = new TypeReference<>() {};

  /** Parses a JSON object string into a map. Returns null on failure. */
  public static Map<String, Object> parseObjectOrNull(String json) {
    if (json == null || json.isBlank()) return null;
    try {
      return OM.readValue(json, MAP_REF);
    } catch (Exception e) {
      return null;
    }
  }

  /** Serializes a value to JSON. Returns null on failure. */
  public static String stringifyOrNull(Object v) {
    if (v == null) return null;
    try {
      return OM.writeValueAsString(v);
    } catch (Exception e) {
      return null;
    }
  }
}