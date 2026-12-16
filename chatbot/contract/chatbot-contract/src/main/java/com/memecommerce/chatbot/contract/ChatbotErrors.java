package com.memecommerce.chatbot.contract;

import com.memecommerce.chatbot.domain.entity.ChatbotValue;
import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import com.memecommerce.common.error.exception.BusinessException;

public final class ChatbotErrors {
  private ChatbotErrors() {}

  public static int maximumBodyLength() {
    return ChatbotValue.BODY_LIMIT.getValue();
  }

  public static BusinessException invalidBody() {
    return new ChatbotCustomException(ChatExceptionCode.INVALID_BODY);
  }

  public static BusinessException invalidJson() {
    return new ChatbotCustomException(ChatExceptionCode.INVALID_JSON);
  }

  public static BusinessException unavailable() {
    return new ChatbotCustomException(ChatExceptionCode.OPERATION_FAILED);
  }
}
