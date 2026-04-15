package com.memecommerce.platform.adapters.lambda.ddb;

import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AWS Lambda events의 AttributeValue -> Object 변환 유틸.
 * - JSON 유틸로 두지 말고 ddb 패키지에 둬야 관심사가 맞음.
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

    // DynamoDB Streams AttributeValue는 여러 필드 중 1개만 채워지는 패턴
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

    // 필요 시 SS/NS/BS 처리 확장 가능
    return null;
  }

  private static Object parseNumberBestEffort(String n) {
    if (n == null || n.isBlank()) return null;
    try {
      if (n.contains(".") || n.contains("e") || n.contains("E")) return Double.parseDouble(n);
      return Long.parseLong(n);
    } catch (Exception e) {
      // 숫자가 너무 크거나 포맷이 애매하면 문자열로 보존
      return n;
    }
  }
}
