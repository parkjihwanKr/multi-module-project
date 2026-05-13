package com.memecommerce.platform.lambda.ddb;

import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AWS Lambda events??AttributeValue -> Object ë³€??? í‹¸.
 * - JSON ? í‹¸ë¡??ì? ë§ê³  ddb ?¨í‚¤ì§€???¬ì•¼ ê´€?¬ì‚¬ê°€ ë§ìŒ.
 */
public final class DdbAvConverter {
  private DdbAvConverter() {}

  /** AttributeValue(M) -> Map<String,Object> */
  public static Map<String, Object> avMapToObjectMap(Map<String, AttributeValue> m) {
    if (m == null || m.isEmpty()) return Map.of();
    Map<String, Object> out = new LinkedHashMap<>();
    for (Map.Entry<String, AttributeValue> e : m.entrySet()) {
      out.put(e.getKey(), avToObject(e.getValue()));
    }
    return out;
  }

  /** AttributeValue -> Object (String/Number/Boolean/Map/List/null) */
  public static Object avToObject(AttributeValue v) {
    if (v == null) return null;

    // DynamoDB Streams AttributeValue???¬ëŸ¬ ?„ë“œ ì¤?1ê°œë§Œ ì±„ì›Œì§€???¨í„´
    if (v.getS() != null) return v.getS();
    if (v.getN() != null) return parseNumberBestEffort(v.getN());
    if (v.getBOOL() != null) return v.getBOOL();
    if (Boolean.TRUE.equals(v.getNULL())) return null;

    if (v.getM() != null && !v.getM().isEmpty()) {
      return avMapToObjectMap(v.getM());
    }
    if (v.getL() != null && !v.getL().isEmpty()) {
      List<Object> list = new ArrayList<>(v.getL().size());
      for (AttributeValue x : v.getL()) list.add(avToObject(x));
      return list;
    }

    // ?„ìš” ??SS/NS/BS ì²˜ë¦¬ ?•ì¥ ê°€??
    return null;
  }

  private static Object parseNumberBestEffort(String n) {
    if (n == null || n.isBlank()) return null;
    try {
      if (n.contains(".") || n.contains("e") || n.contains("E")) return Double.parseDouble(n);
      return Long.parseLong(n);
    } catch (Exception e) {
      // ?«ìê°€ ?ˆë¬´ ?¬ê±°???¬ë§·??? ë§¤?˜ë©´ ë¬¸ì?´ë¡œ ë³´ì¡´
      return n;
    }
  }
}
