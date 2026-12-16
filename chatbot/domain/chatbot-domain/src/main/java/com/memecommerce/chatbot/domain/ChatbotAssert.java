package com.memecommerce.chatbot.domain;

import com.memecommerce.chatbot.domain.entity.ChatbotField;
import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;

public final class ChatbotAssert {
  private ChatbotAssert() {}

  public static String requireNonBlank(ChatbotField field, String value) {
    try {
      return ValidationAssert.requireNonBlank(field.getCode(), value);
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.CONTRACT_FAILED, exception);
    }
  }

  public static <T> T requireNonNull(ChatbotField field, T value) {
    try {
      return ValidationAssert.requireNonNull(field.getCode(), value);
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.CONTRACT_FAILED, exception);
    }
  }

  public static <T> List<T> copyList(ChatbotField field, List<T> values) {
    try {
      return List.copyOf(requireNonNull(field, values));
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.CONTRACT_FAILED, exception);
    }
  }
}
