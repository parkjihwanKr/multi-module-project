package com.memecommerce.platform.adapters.core.json;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;

public final class Jsons {
  private Jsons() {}

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final TypeReference<Map<String, Object>> MAP_REF = new TypeReference<>() {};

  /** JSON 문자열이 object(map) 형태일 때만 Map으로 파싱. 실패하면 null */
  public static Map<String, Object> parseObjectOrNull(String json) {
    if (json == null || json.isBlank()) return null;
    try {
      return OM.readValue(json, MAP_REF);
    } catch (Exception e) {
      return null;
    }
  }

  /** 어떤 객체든 JSON으로. 실패하면 null */
  public static String stringifyOrNull(Object v) {
    if (v == null) return null;
    try {
      return OM.writeValueAsString(v);
    } catch (Exception e) {
      return null;
    }
  }
}
