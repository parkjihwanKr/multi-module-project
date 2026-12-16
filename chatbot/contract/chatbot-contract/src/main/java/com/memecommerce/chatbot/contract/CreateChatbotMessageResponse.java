package com.memecommerce.chatbot.contract;

import com.memecommerce.chatbot.domain.ChatbotAssert;
import com.memecommerce.chatbot.domain.entity.ChatbotField;
import java.util.List;
import lombok.Getter;

@Getter
public final class CreateChatbotMessageResponse {
  private final String answer;
  private final String kind;
  private final List<ChatbotProductResponse> products;
  private final List<String> sources;

  public CreateChatbotMessageResponse(
      String answer, String kind, List<ChatbotProductResponse> products, List<String> sources) {
    this.answer = ChatbotAssert.requireNonBlank(ChatbotField.ANSWER, answer);
    this.kind = ChatbotAssert.requireNonBlank(ChatbotField.KIND, kind);
    this.products = ChatbotAssert.copyList(ChatbotField.PRODUCTS, products);
    this.sources = ChatbotAssert.copyList(ChatbotField.SOURCES, sources);
  }
}
