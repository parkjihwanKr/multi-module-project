package com.memecommerce.chatbot.domain.policy;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** 고객센터의 이용 안내와 상품을 직접 찾아 달라는 요청을 구분한다. */
public final class ChatbotSupportIntentPolicy {
  private static final Pattern SUPPORT_TOPIC = Pattern.compile(
      "로그인|로그아웃|회원가입|비밀번호|인증|주문|결제|배송|환불|교환|반품|취소|탈퇴|고객센터");
  private static final Pattern FEATURE_HELP = Pattern.compile(
      "사용법|이용법|사용방법|이용방법|어떻게사용|어떻게이용|어디서|어디에|어디있|무슨기능|어떤기능");
  private static final Pattern RECOMMENDATION_REQUEST = Pattern.compile(
      "추천(?:해|좀|부탁|받|하|할)|코디(?:해|좀|부탁)|뭐입|무엇을입|어떤옷|\\brecommend\\b");
  private static final Pattern PRODUCT = Pattern.compile(
      "상품|제품|옷|의류|신발|가방|액세서리|악세서리|키링|후드|셔츠|바지|원피스|룩|코디|ootd|선물");
  private static final Pattern SEARCH_REQUEST = Pattern.compile("찾아|골라|보여|있어|있나|있니|살까|구매할");

  private ChatbotSupportIntentPolicy() {}

  public static boolean isProductRequest(String message) {
    if (message == null || message.isBlank()) return false;
    String text = Normalizer.normalize(message, Normalizer.Form.NFKC)
        .toLowerCase(Locale.ROOT).replaceAll("[\\p{Z}\\s]+", "");
    // 1) 로그인·결제 및 추천 기능 사용법은 고객센터에서 계속 안내한다.
    if (SUPPORT_TOPIC.matcher(text).find() || FEATURE_HELP.matcher(text).find()) return false;
    // 2) 직접 추천·코디 요청 또는 상품 검색 요청은 상품 추천 기능으로 안내한다.
    return RECOMMENDATION_REQUEST.matcher(text).find()
        || (PRODUCT.matcher(text).find() && SEARCH_REQUEST.matcher(text).find());
  }
}
