package com.memecommerce.commerce.catalog.app.search.policy;

import com.memecommerce.common.domain.catalog.CatalogSearchText;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;

/** 상품명 검색 전용 정책. 의미 검색 후보를 현재 상품명의 문자 일치도로 다시 검증한다. */
public final class CatalogTitleSimilarityPolicy {

  private final double minimumJaccard;
  private static final java.util.regex.Pattern NUMBER = java.util.regex.Pattern.compile("\\p{N}+");

  public CatalogTitleSimilarityPolicy(double minimumJaccard) {
    if (!Double.isFinite(minimumJaccard) || minimumJaccard <= 0 || minimumJaccard > 1)
      throw new IllegalArgumentException("상품명 자카드 기준은 0 초과 1 이하여야 합니다.");

    this.minimumJaccard = minimumJaccard;
  }

  public Match compare(String keyword, String title) {
    // 1) 표시용 원문은 유지하고 비교용 문자열만 정규화한다.
    String normalizedQuery = CatalogSearchText.normalize(keyword);
    String normalizedTitle = CatalogSearchText.normalize(title);
    String compactQuery = normalizedQuery.replace(" ", "");
    String compactTitle = normalizedTitle.replace(" ", "");

    if (compactQuery.isEmpty() || compactTitle.isEmpty()) return new Match(0, 0);

    // 정규화한 전체 이름이 같으면 가장 높은 등급을 부여한다.
    if (compactQuery.equals(compactTitle)) return new Match(3, 1);

    // 검색어의 숫자 단위는 상품명에도 있어야 한다. 숫자 앞의 0을 제거해 01과 1을 같은 값으로 비교한다.
    // 숫자를 통째로 비교하므로 1은 10과 일치하지 않는다.
    normalizedQuery = normalizeNumbers(normalizedQuery);
    normalizedTitle = normalizeNumbers(normalizedTitle);
    Set<String> queryNumbers = numbers(normalizedQuery);
    if (!numbers(normalizedTitle).containsAll(queryNumbers)) return new Match(0, 0);

    compactQuery = normalizedQuery.replace(" ", "");
    compactTitle = normalizedTitle.replace(" ", "");

    // 2) 검색 단어를 모두 포함한 상품은 등급 2로 분류하고, 동점 정렬에 쓸 자카드 점수도 계산한다.
    boolean containsAllWords = true;
    for (String word : normalizedQuery.split(" ")) {
      if (!compactTitle.contains(word)) {
        containsAllWords = false;
        break;
      }
    }
    double jaccard = jaccard(grams(compactQuery), grams(compactTitle));
    if (containsAllWords) {
      return new Match(2, jaccard);
    }

    // 3) 단어가 모두 포함되지 않았으면 두 글자 이상이고 자카드 기준을 통과한 경우에 등급 1을 부여한다.
    if (compactQuery.codePointCount(0, compactQuery.length()) < 2 || jaccard < minimumJaccard) {
      return new Match(0, jaccard);
    }
    return new Match(1, jaccard);
  }

  private static Set<String> grams(String text) {
    // 한글과 이모지의 UTF-16 문자가 잘리지 않도록 코드 포인트로 2·3-gram을 만든다.
    int[] points = text.codePoints().toArray();
    Set<String> grams = new HashSet<>();
    for (int size = 2; size <= 3; size++) {
      for (int start = 0; start + size <= points.length; start++) {
        grams.add(new String(points, start, size));
      }
    }
    return grams;
  }

  private static String normalizeNumbers(String text) {
    return NUMBER.matcher(text).replaceAll(match -> match.group().replaceFirst("^0+(?=\\d)", ""));
  }

  private static Set<String> numbers(String text) {
    Set<String> numbers = new HashSet<>();
    NUMBER.matcher(text).results().forEach(match -> numbers.add(match.group()));
    return numbers;
  }

  private static double jaccard(Set<String> left, Set<String> right) {
    // 중복을 제거한 n-gram 집합의 교집합 크기 / 합집합 크기로 비교한다.
    if (left.isEmpty() || right.isEmpty()) {
      return 0;
    }
    Set<String> intersection = new HashSet<>(left);
    intersection.retainAll(right);
    int union = left.size() + right.size() - intersection.size();
    return (double) intersection.size() / union;
  }

  @Getter
  public static final class Match {
    private final int priority;
    private final double similarity;

    private Match(int priority, double similarity) {
      this.priority = priority;
      this.similarity = similarity;
    }

    public boolean containsAllSearchTerms() {
      // 전체 일치와 모든 검색어 포함은 홍보 상품에도 사용할 수 있는 관련도다.
      return priority >= 2;
    }

    public boolean isAccepted() {
      return priority > 0;
    }
  }
}
