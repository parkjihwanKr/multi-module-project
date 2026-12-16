package com.memecommerce.chatbot.api;

import com.memecommerce.chatbot.contract.CreateChatbotMessageRequest;

public final class ChatbotApiConverter {
  private ChatbotApiConverter() {}

  public static CreateChatbotMessageRequest toCreateRequest(String id, ChatbotRequestDto dto) {
    if (dto == null) {
      throw CreateChatbotMessageRequest.invalidBody();
    }
    return CreateChatbotMessageRequest.of(
        id, dto.getMessage(), dto.getMode(), dto.getSourceType(),
        dto.getCategory(), dto.getStatus(), dto.getTags(), dto.getColors(), dto.getSizes());
  }
}
