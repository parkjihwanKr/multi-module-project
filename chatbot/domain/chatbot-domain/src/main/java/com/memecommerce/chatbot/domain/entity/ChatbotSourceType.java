package com.memecommerce.chatbot.domain.entity;

import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import java.util.Locale;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ChatbotSourceType {
  PRODUCT("PRODUCT", "/products/"), EMOJI("EMOJI", "/emojis/"),
  MEME_EMOJI("MEME_EMOJI", "/meme-emojis/"), EMOJI_ITEM("EMOJI_ITEM", "/products/");

  private final String code;
  private final String detailPath;

  public static ChatbotSourceType fromCode(String code) {
    for (ChatbotSourceType type : values()) {
      if (code != null && type.code.equals(code.trim().toUpperCase(Locale.ROOT))) {
        return type;
      }
    }
    throw new ChatbotCustomException(ChatExceptionCode.INVALID_SOURCE_TYPE);
  }
}
