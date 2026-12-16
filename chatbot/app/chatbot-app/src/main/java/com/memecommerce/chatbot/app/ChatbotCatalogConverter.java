package com.memecommerce.chatbot.app;

import com.memecommerce.chatbot.contract.ChatbotCatalogCandidate;
import com.memecommerce.commerce.catalog.port.export.usecase.snapshot.ChatbotCatalogSnapshot;

final class ChatbotCatalogConverter {
  private ChatbotCatalogConverter() {}

  static ChatbotCatalogCandidate from(ChatbotCatalogSnapshot item) {
    return ChatbotCatalogCandidate.of(
        item.getCatalogId(),
        item.getSourceId(),
        item.getSourceType(),
        item.getTitle(),
        item.getDescription(),
        item.getPrice(),
        item.getThumbnailImageKey(),
        item.getCategory(),
        item.getStatus(),
        item.getTags(),
        item.getColors(),
        item.getSizes());
  }
}
