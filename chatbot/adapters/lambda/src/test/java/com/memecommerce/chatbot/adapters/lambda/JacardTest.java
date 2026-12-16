package com.memecommerce.chatbot.adapters.lambda;

import java.util.HashSet;
import java.util.Set;

public class JacardTest {
  public static void main(String[] args){
    String param1 = "자카드 유사도 테스트1";
    String param2 = "자카드 유사도 테스트2";
    String param3 = "코사인 유사도 테스트3";
    String param4 = "유클리드 유사도 테스트4";

    double jacard = calcJacard(param1, param2);
    System.out.println("jacard1 test : "+ jacard);

    double jacard2 = calcJacard(param1, param3);
    System.out.println("jacard2 test : "+ jacard2);

    double jacard3 = calcJacard(param1, param4);
    System.out.println("jacard3 test : "+ jacard3);
  }

  private static Set<String> get2GramSet(String param) {
    Set<String> twoGramSet = new HashSet<>(100);
    if (param.length() <= 2) {
      twoGramSet.add(param);
      return twoGramSet;
    }

    for(int i = 0; i < param.length() - 1; i++)
      twoGramSet.add(param.substring(i, i+2));

    return twoGramSet;
  }

  private static double calcJacard(String param, String target){
    if (param == null || target == null) return 0.0;

    Set<String> param1NgramSet = get2GramSet(param);
    Set<String> targetNgramSet = get2GramSet(target);

    // 1) 2-gram 토큰 생성 및 집합 주입 (중간 배열 가비지 생성 원천 차단)
    if (param1NgramSet.isEmpty() && targetNgramSet.isEmpty()) return 1.0;
    if (param1NgramSet.isEmpty() || targetNgramSet.isEmpty()) return 0.0;

    // 2) 교집합 크기 계산
    int intersectionSize = 0;
    for (String token : param1NgramSet) {
      // targetNgramSet 안에 `token`이 같은게 있는지? -> for문을 통해 확인하는 것과 같은 효과이나, contain 함수를 통해 최적화
      if (targetNgramSet.contains(token)) intersectionSize++;
    }

    // 3) 합집합 크기 계산 (새로운 Set 객체 생성 없이 수학적 공식 적용)
    int unionSize = param1NgramSet.size() + targetNgramSet.size() - intersectionSize;

    return (double) intersectionSize / unionSize;
  }
}
