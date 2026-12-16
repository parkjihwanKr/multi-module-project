package com.memecommerce.chatbot.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public final class ChatbotCustomException extends BusinessException {
  private final ChatExceptionCode code;

  public ChatbotCustomException(ChatExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public ChatExceptionCode getCode() {
    return code;
  }

  public static ChatbotCustomException from(ChatExceptionCode code, Throwable cause) {
    if (cause instanceof ChatbotCustomException exception) {
      return exception;
    }
    ChatbotCustomException exception = new ChatbotCustomException(code);
    exception.initCause(cause);
    return exception;
  }
}
