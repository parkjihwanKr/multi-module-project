package com.memecommerce.platform.core.json;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;

public final class Jsons {
  private Jsons() {}

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final TypeReference<Map<String, Object>> MAP_REF = new TypeReference<>() {};

  /** JSON ë¬¸ì?´ì´ object(map) ?•íƒœ???Œë§Œ Map?¼ë¡œ ?Œì‹±. ?¤íŒ¨?˜ë©´ null */
  public static Map<String, Object> parseObjectOrNull(String json) {
    if (json == null || json.isBlank()) return null;
    try {
      return OM.readValue(json, MAP_REF);
    } catch (Exception e) {
      return null;
    }
  }

  /** ?´ë–¤ ê°ì²´??JSON?¼ë¡œ. ?¤íŒ¨?˜ë©´ null */
  public static String stringifyOrNull(Object v) {
    if (v == null) return null;
    try {
      return OM.writeValueAsString(v);
    } catch (Exception e) {
      return null;
    }
  }
}
