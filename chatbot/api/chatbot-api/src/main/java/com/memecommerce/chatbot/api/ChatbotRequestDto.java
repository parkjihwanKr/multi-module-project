package com.memecommerce.chatbot.api;

import java.util.List;
import lombok.Getter;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.extern.jackson.Jacksonized;

@Getter
@Builder
@AllArgsConstructor
@Jacksonized
public final class ChatbotRequestDto {
  private final String message;
  private final String mode;
  private final String sourceType;
  private final String category;
  private final String status;
  private final List<String> tags;
  private final List<String> colors;
  private final List<String> sizes;
}
