package com.memecommerce.common.infra;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

/**
 * CursorCodec
 *
 * <목적>
 * - DynamoDB 페이지네이션에서 사용되는 LastEvaluatedKey(Map<String, AttributeValue>)를
 *   API 계층에서 다루기 쉬운 "URL-safe Base64 문자열 커서"로 인/디코딩하는 유틸 클래스입니다.
 *
 * <왜 필요한가?>
 * - 클라이언트에 다음 페이지를 요청할 때 넘겨주는 커서는 문자열이어야 안전하고 편리합니다.
 * - DynamoDB의 키맵은 바이너리/숫자/문자열/집합 타입을 포함하므로 단순 문자열화가 어렵습니다.
 * - 본 클래스는 해당 키맵을 "가벼운 JSON"으로 직렬화한 후, Base64(URL-safe, padding 제거)로
 *   최종 문자열 커서를 생성합니다.
 *
 * <주요 특징>
 * - 지원 타입: S(문자열), N(숫자), B(바이너리), SS/NS/BS(집합류)
 * - 잘못되거나 변조된 커서가 들어오면 IllegalArgumentException을 잡아서 "빈 맵"을 돌려주므로
 *   안전하게 무시할 수 있습니다(서버가 400을 줄지, 무시하고 첫 페이지로 볼지는 상위 레이어 정책).
 * - Jackson 같은 외부 JSON 라이브러리 없이, 경량 파서/직렬화기로 동작합니다.
 *
 * <사용 예시>
 * - 인코딩(응답 생성 시):
 *     String nextCursor = CursorCodec.encode(page.lastEvaluatedKey());
 * - 디코딩(요청 수신 시):
 *     Map<String, AttributeValue> eks = CursorCodec.decode(requestCursor);
 *     // eks를 EnhancedClient의 ExclusiveStartKey로 설정
 */
public final class CursorCodec {
  private CursorCodec() {}

  /**
   * LastEvaluatedKey(Map<String, AttributeValue>) -> Base64(URL-safe) 문자열 커서
   *
   * @param lastKey DynamoDB가 반환한 마지막 평가 키(다음 페이지 시작점)
   * @return URL-safe Base64 문자열 (커서), 더 없으면 null
   */
  public static String encode(Map<String, AttributeValue> lastKey) {
    if (lastKey == null || lastKey.isEmpty()) return null;
    String json = AttributeJson.toJson(lastKey); // 가벼운 JSON으로 직렬화
    return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes());
  }

  /**
   * Base64(URL-safe) 문자열 커서 -> ExclusiveStartKey(Map<String, AttributeValue>)
   *
   * @param cursor 클라이언트가 전달한 커서 문자열
   * @return ExclusiveStartKey로 그대로 쓸 수 있는 키 맵(잘못된 커서면 빈 맵)
   */
  public static Map<String, AttributeValue> decode(String cursor) {
    if (cursor == null || cursor.isBlank()) return Collections.emptyMap();
    try {
      String json = new String(Base64.getUrlDecoder().decode(cursor));
      return AttributeJson.fromJson(json); // 가벼운 JSON 역직렬화
    } catch (IllegalArgumentException e) {
      // 변조/파싱실패 등 비정상 커서는 무시(빈 맵)
      return Collections.emptyMap();
    }
  }

  /**
   * AttributeJson
   *
   * - DynamoDB AttributeValue 맵 <-> "가벼운 JSON" 간 직렬화/역직렬화를 담당합니다.
   * - 외부 라이브러리를 쓰지 않기 위한 경량 구현이며, 지원 타입만 다룹니다.
   */
  static final class AttributeJson {
    /** 맵 -> JSON 문자열 */
    static String toJson(Map<String, AttributeValue> m) {
      StringBuilder sb = new StringBuilder("{");
      boolean first = true;
      for (Map.Entry<String, AttributeValue> e : m.entrySet()) {
        if (!first) sb.append(',');
        first = false;
        sb.append('"').append(escape(e.getKey())).append('"').append(':');
        sb.append(attrToJson(e.getValue()));
      }
      sb.append('}');
      return sb.toString();
    }

    /** JSON 문자열 -> 맵 */
    static Map<String, AttributeValue> fromJson(String json) {
      return SimpleJsonAttrParser.parse(json);
    }

    /** 단일 AttributeValue를 JSON 조각으로 직렬화 */
    private static String attrToJson(AttributeValue v) {
      if (v.s() != null) return '{' + kv("S", escape(v.s())) + '}';
      if (v.n() != null) return '{' + kv("N", escape(v.n())) + '}';
      if (v.b() != null)
        return '{' + kv("B",
            Base64.getEncoder().encodeToString(v.b().asByteArray())) + '}';
      if (v.ss() != null && !v.ss().isEmpty()) return '{' + kvArr("SS", v.ss()) + '}';
      if (v.ns() != null && !v.ns().isEmpty()) return '{' + kvArr("NS", v.ns()) + '}';
      if (v.bs() != null && !v.bs().isEmpty()) {
        List<String> enc = v.bs().stream()
            .map(b -> Base64.getEncoder().encodeToString(b.asByteArray()))
            .toList();
        return '{' + kvArr("BS", enc) + '}';
      }
      // 알 수 없는/빈 값은 null로
      return "null";
    }

    /** "키":"값" 형태 */
    private static String kv(String k, String v) { return '"' + k + "\":" + '"' + v + '"'; }

    /** 배열 타입 직렬화: "키":["v1","v2",...] */
    private static String kvArr(String k, List<String> vs) {
      String joined = vs.stream().map(s -> '"' + escape(s) + '"')
          .reduce((a, b) -> a + ',' + b).orElse("");
      return '"' + k + "\":[" + joined + "]";
    }

    /** JSON 안전 이스케이프 */
    private static String escape(String s) {
      return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
  }

  /**
   * SimpleJsonAttrParser
   *
   * - 본 클래스가 생성하는 "가벼운 JSON"만 파싱하는 특화 파서입니다.
   * - 프로덕션에서 Jackson을 이미 쓰고 있다면 대체를 권장합니다.
   */
  static final class SimpleJsonAttrParser {
    /** JSON -> Map<String, AttributeValue> */
    static Map<String, AttributeValue> parse(String json) {
      java.util.Map<String, AttributeValue> out = new java.util.HashMap<>();
      String trimmed = json.trim();
      if (trimmed.length() < 2) return out;
      String body = trimmed.substring(1, trimmed.length() - 1).trim();
      if (body.isEmpty()) return out;

      // 최상위 { ... } 안에서 중괄호 깊이를 추적하며 안전 분할
      int i = 0, depth = 0;
      StringBuilder tok = new StringBuilder();
      List<String> pairs = new ArrayList<>();
      while (i < body.length()) {
        char c = body.charAt(i++);
        if (c == '{') depth++;
        if (c == '}') depth--;
        if (c == ',' && depth == 0) {
          pairs.add(tok.toString());
          tok.setLength(0);
          continue;
        }
        tok.append(c);
      }
      if (tok.length() > 0) pairs.add(tok.toString());

      // "key": { "S":"..." } 형태 파싱
      for (String p : pairs) {
        String[] kv = p.split(":", 2);
        if (kv.length != 2) continue;
        String key = unquote(kv[0].trim());
        String val = kv[1].trim();
        out.put(key, parseAttr(val));
      }
      return out;
    }

    /** 단일 AttributeValue 조각 파싱 */
    private static AttributeValue parseAttr(String val) {
      if (val.equals("null")) return AttributeValue.builder().nul(true).build();
      String t = val.trim();
      if (t.startsWith("{")) {
        // {"S":"..."} 와 같은 형태
        String inner = t.substring(1, t.length()-1);
        String[] kv = inner.split(":", 2);
        String type = unquote(kv[0].trim());
        String raw = kv[1].trim();
        if (type.equals("S"))
          return AttributeValue.builder().s(unquote(raw)).build();
        if (type.equals("N"))
          return AttributeValue.builder().n(unquote(raw)).build();
        if (type.equals("B"))
          return AttributeValue.builder().b(
              software.amazon.awssdk.core.SdkBytes.fromByteArray(
                  java.util.Base64.getDecoder().decode(unquote(raw)))).build();
        if (type.equals("SS"))
          return AttributeValue.builder().ss(parseArray(raw)).build();
        if (type.equals("NS"))
          return AttributeValue.builder().ns(parseArray(raw)).build();
        if (type.equals("BS")) {
          List<String> enc = parseArray(raw);
          List<SdkBytes> bs = enc.stream()
              .map(s -> SdkBytes.fromByteArray(Base64.getDecoder().decode(s)))
              .toList();
          return AttributeValue.builder().bs(bs).build();
        }
      }
      // 지원하지 않는/예상치 못한 형태는 null 플래그로 처리
      return AttributeValue.builder().nul(true).build();
    }

    /** "문자열" 따옴표 제거 및 역이스케이프 */
    private static String unquote(String s) {
      String t = s.trim();
      if (t.startsWith("\"") && t.endsWith("\"")) t = t.substring(1, t.length()-1);
      return t.replace("\\\"", "\"").replace("\\\\", "\\");
    }

    /** ["a","b",...] 배열 파싱 */
    private static java.util.List<String> parseArray(String s) {
      String t = s.trim();
      if (t.startsWith("[")) t = t.substring(1);
      if (t.endsWith("]")) t = t.substring(0, t.length()-1);
      if (t.isBlank()) return java.util.List.of();

      java.util.List<String> out = new java.util.ArrayList<>();
      int i = 0;
      StringBuilder sb = new StringBuilder();
      boolean inStr = false;
      while (i < t.length()) {
        char c = t.charAt(i++);
        if (c == '"') { inStr = !inStr; continue; }
        if (c == ',' && !inStr) { out.add(sb.toString()); sb.setLength(0); continue; }
        sb.append(c);
      }
      if (sb.length() > 0) out.add(sb.toString());

      // 각 원소의 따옴표/이스케이프 제거
      for (int j=0;j<out.size();j++)
        out.set(j, out.get(j).trim()
            .replace("\\\"", "\"")
            .replace("\\\\", "\\"));
      return out;
    }
  }
}
