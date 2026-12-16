package com.memecommerce.chatbot.domain.entity;

import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ChatbotId {
  SUPPORT("support");

  private final String code;

  public static ChatbotId fromCode(String code) {
    for (ChatbotId id : values()) {
      if (id.code.equals(code)) {
        return id;
      }
    }
    throw new ChatbotCustomException(ChatExceptionCode.INVALID_CHATBOT);
  }
}
