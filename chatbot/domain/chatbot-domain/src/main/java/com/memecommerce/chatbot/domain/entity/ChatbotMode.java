package com.memecommerce.chatbot.domain.entity;

import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import java.util.Locale;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ChatbotMode {
  AUTO("AUTO"), CATALOG("CATALOG"), GUIDE("GUIDE");

  private final String code;

  public static ChatbotMode fromCode(String code) {
    String normalized = code == null || code.isBlank() ? AUTO.code : code.trim().toUpperCase(Locale.ROOT);
    for (ChatbotMode mode : values()) {
      if (mode.code.equals(normalized)) {
        return mode;
      }
    }
    throw new ChatbotCustomException(ChatExceptionCode.INVALID_MODE);
  }
}
