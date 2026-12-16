package com.memecommerce.chatbot.domain.policy;

import java.util.regex.Pattern;

public final class ChatbotRecommendationPolicy {
  private static final Pattern CONVERSATIONAL_MESSAGE = Pattern.compile(
      "(?:안녕(?:하세요|하십니까|하세용|하세여)?|안뇽|반가워(?:요)?|하이|헬로|hello|hi|hey"
          + "|고마워(?:요)?|감사(?:합니다|해요)|잘가(?:요)?|바이|bye|너는?\\s*누구(?:야|세요)?|누구세요)",
      Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
  private static final Pattern UNAVAILABLE_ATTRIBUTES = Pattern.compile(
      "소재|원단|두께|두꺼|두툼|얇|보온|기모|계절|날씨|봄|여름|가을|겨울|핏|착용감"
          + "|\\b(material|fabric|thickness|season|weather|fit)\\b",
      Pattern.CASE_INSENSITIVE);

  private ChatbotRecommendationPolicy() {}

  public static boolean isConversationalMessage(String message) {
    return message != null && CONVERSATIONAL_MESSAGE.matcher(
        message.trim().replaceAll("[\\p{P}\\p{S}]+", "").trim()).matches();
  }

  public static boolean needsUnavailableAttributeNotice(String message) {
    return message != null && UNAVAILABLE_ATTRIBUTES.matcher(message).find();
  }
}
