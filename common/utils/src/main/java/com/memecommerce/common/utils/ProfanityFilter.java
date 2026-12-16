package com.memecommerce.common.utils;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 경량 비속어 필터.
 * - 정규화(NFKC, 소문자), 리트스피크 치환, 반복 문자 축소, 공백/기호 무시(옵션)
 * - 금칙어(고정 토큰) + 정규식 패턴 기반 탐지
 * - 원문 인덱스를 유지한 상태로 마스킹 처리
 */
public final class ProfanityFilter {

  public static final class Match {
    public final int start;    // 시작 인덱스(포함)
    public final int end;      // 종료 인덱스(미포함)
    public final String token; // 정규화된 뷰에서 매칭된 토큰

    public Match(int start, int end, String token) {
      this.start = start;
      this.end = end;
      this.token = token;
    }

    @Override
    public String toString() {
      return "Match{start=" + start + ", end=" + end + ", token='" + token + "'}";
    }
  }

  public static final class Config {
    /** 정규화 후(소문자) 정확히 일치시킬 금칙어 집합 */
    public final Set<String> bannedTokens;
    /** 정규화된 문자열에 적용할 패턴 목록 */
    public final List<Pattern> bannedPatterns;
    /** 3회 이상 연속 문자를 2개로 축소할지 */
    public final boolean collapseRepeats;
    /** 정규화 뷰에서 공백/기호를 무시할지 */
    public final boolean ignoreSpacesAndSymbols;
    /** 간단한 리트스피크 매핑 적용 여부(0→o, 1→i, 3→e, 4→a, 5→s, 7→t, 8→b) */
    public final boolean applyLeetMapping;
    /** 마스킹 문자 */
    public final char maskChar;

    private Config(Builder b) {
      this.bannedTokens = Collections.unmodifiableSet(new HashSet<>(b.bannedTokens));
      this.bannedPatterns = Collections.unmodifiableList(new ArrayList<>(b.bannedPatterns));
      this.collapseRepeats = b.collapseRepeats;
      this.ignoreSpacesAndSymbols = b.ignoreSpacesAndSymbols;
      this.applyLeetMapping = b.applyLeetMapping;
      this.maskChar = b.maskChar;
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
      private Set<String> bannedTokens = new HashSet<>();
      private List<Pattern> bannedPatterns = new ArrayList<>();
      private boolean collapseRepeats = true;
      private boolean ignoreSpacesAndSymbols = true;
      private boolean applyLeetMapping = true;
      private char maskChar = '*';

      public Builder bannedTokens(Collection<String> tokens) {
        this.bannedTokens = new HashSet<>(tokens);
        return this;
      }
      public Builder addToken(String token) {
        this.bannedTokens.add(token);
        return this;
      }
      public Builder bannedPatterns(Collection<Pattern> pats) {
        this.bannedPatterns = new ArrayList<>(pats);
        return this;
      }
      public Builder addPattern(Pattern p) {
        this.bannedPatterns.add(p);
        return this;
      }
      public Builder collapseRepeats(boolean v) { this.collapseRepeats = v; return this; }
      public Builder ignoreSpacesAndSymbols(boolean v) { this.ignoreSpacesAndSymbols = v; return this; }
      public Builder applyLeetMapping(boolean v) { this.applyLeetMapping = v; return this; }
      public Builder maskChar(char c) { this.maskChar = c; return this; }

      public Config build() {
        // 금칙어는 NFKC + 소문자로 정규화하여 저장
        Set<String> normed = new HashSet<>();
        for (String t : bannedTokens) {
          if (t == null || t.isBlank()) continue;
          normed.add(basicNormalize(t));
        }
        this.bannedTokens = normed;
        return new Config(this);
      }
    }
  }

  private final Config cfg;

  public ProfanityFilter(Config cfg) {
    this.cfg = cfg;
  }

  public boolean contains(String text) {
    return !findAll(text).isEmpty();
  }

  public List<Match> findAll(String text) {
    if (text == null || text.isEmpty()) return Collections.emptyList();

    View v = normalizeView(text, cfg);
    List<Match> out = new ArrayList<>();

    // 1) 토큰 기반 탐색(정확 일치)
    for (String token : cfg.bannedTokens) {
      if (token.isEmpty()) continue;
      int from = 0;
      while (from <= v.norm.length() - token.length()) {
        int i = v.norm.indexOf(token, from);
        if (i < 0) break;
        int startOrig = v.mapToOriginal(i);
        int endOrig = v.mapToOriginal(i + token.length() - 1) + 1;
        out.add(new Match(startOrig, endOrig, token));
        from = i + token.length();
      }
    }

    // 2) 패턴 기반 탐색(교란/변형 대응)
    for (Pattern p : cfg.bannedPatterns) {
      Matcher m = p.matcher(v.norm);
      while (m.find()) {
        int start = m.start();
        int end = m.end();
        int startOrig = v.mapToOriginal(start);
        int endOrig = v.mapToOriginal(end - 1) + 1;
        String tok = v.norm.substring(start, end);
        out.add(new Match(startOrig, endOrig, tok));
      }
    }

    // 중복/겹침 병합
    out.sort(Comparator.comparingInt(m -> m.start));
    out = mergeOverlaps(out);
    return out;
  }

  public String censor(String text) {
    List<Match> ms = findAll(text);
    if (ms.isEmpty()) return text;
    StringBuilder sb = new StringBuilder(text);
    for (Match m : ms) {
      for (int i = m.start; i < m.end && i < sb.length(); i++) {
        sb.setCharAt(i, cfg.maskChar);
      }
    }
    return sb.toString();
  }

  private static final Pattern REPEAT_PATTERN = Pattern.compile("(.)\\1{2,}"); // 3회 이상 → 2개로 축소
  private static final Map<Character, Character> LEET = Map.of(
      '0','o','1','i','3','e','4','a','5','s','7','t','8','b'
  );

  private static String basicNormalize(String s) {
    if (s == null) return "";
    return Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
  }

  private static final class View {
    final String norm;     // 매칭에 사용할 정규화 문자열
    final int[] indexMap;  // norm[i]가 원문에서 온 위치

    View(String norm, int[] map) {
      this.norm = norm;
      this.indexMap = map;
    }
    int mapToOriginal(int normIdx) {
      if (normIdx < 0) return 0;
      if (normIdx >= indexMap.length) return indexMap[indexMap.length - 1];
      return indexMap[normIdx];
    }
  }

  private static View normalizeView(String original, Config cfg) {
    String base = basicNormalize(original);
    StringBuilder norm = new StringBuilder(base.length());
    List<Integer> map = new ArrayList<>(base.length());

    // 문자 단위 정규화 + 옵션 적용, 동시에 원문 인덱스 매핑 구성
    for (int i = 0; i < original.length(); i++) {
      char oc = original.charAt(i);
      String n = basicNormalize(String.valueOf(oc));
      for (int k = 0; k < n.length(); k++) {
        char c = n.charAt(k);

        if (cfg.ignoreSpacesAndSymbols && !Character.isLetterOrDigit(c)) {
          continue;
        }
        if (cfg.applyLeetMapping) {
          Character mapped = LEET.get(c);
          if (mapped != null) c = mapped;
        }

        norm.append(c);
        map.add(i);
      }
    }

    // 반복 문자 축소(옵션)
    if (cfg.collapseRepeats && norm.length() > 0) {
      StringBuilder collapsed = new StringBuilder(norm.length());
      List<Integer> newMap = new ArrayList<>(map.size());
      Matcher m = REPEAT_PATTERN.matcher(norm);
      int last = 0;
      while (m.find()) {
        for (int p = last; p < m.start(); p++) {
          collapsed.append(norm.charAt(p));
          newMap.add(map.get(p));
        }
        // 동일 문자 2개만 유지
        collapsed.append(norm.charAt(m.start()));
        newMap.add(map.get(m.start()));
        collapsed.append(norm.charAt(m.start()+1));
        newMap.add(map.get(m.start()+1));
        last = m.end();
      }
      for (int p = last; p < norm.length(); p++) {
        collapsed.append(norm.charAt(p));
        newMap.add(map.get(p));
      }
      norm = collapsed;
      map = newMap;
    }

    int[] arr = new int[map.size()];
    for (int i = 0; i < map.size(); i++) arr[i] = map.get(i);
    return new View(norm.toString(), arr);
  }

  private static List<Match> mergeOverlaps(List<Match> in) {
    if (in.isEmpty()) return in;
    List<Match> res = new ArrayList<>();
    Match cur = in.get(0);
    for (int i = 1; i < in.size(); i++) {
      Match m = in.get(i);
      if (m.start <= cur.end) {
        cur = new Match(cur.start, Math.max(cur.end, m.end), cur.token);
      } else {
        res.add(cur);
        cur = m;
      }
    }
    res.add(cur);
    return res;
  }

  public static ProfanityFilter defaultFilter() {
    Config.Builder b = Config.builder()
        .maskChar('*')
        .collapseRepeats(true)
        .ignoreSpacesAndSymbols(true)
        .applyLeetMapping(true);

    b.bannedTokens(defaultTokens());

    // 예시 패턴(placeholder)
    b.bannedPatterns(List.of(
        Pattern.compile("\\bf+o+o+b+a+r+\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
    ));

    return new ProfanityFilter(b.build());
  }

  private static Set<String> defaultTokens() {
    try (var stream = ProfanityFilter.class.getResourceAsStream("/content/profanity-tokens.txt")) {
      if (stream == null) throw new IllegalStateException("금칙어 사전이 구성되지 않았습니다.");
      return new java.io.BufferedReader(new java.io.InputStreamReader(
          stream, java.nio.charset.StandardCharsets.UTF_8)).lines()
          .map(String::trim).filter(line -> !line.isEmpty() && !line.startsWith("#"))
          .collect(java.util.stream.Collectors.toUnmodifiableSet());
    } catch (java.io.IOException exception) {
      throw new IllegalStateException("금칙어 사전을 읽지 못했습니다.", exception);
    }
  }
}
