package com.memecommerce.chatbot.port;

import java.util.List;
import com.memecommerce.chatbot.contract.ChatbotCatalogCandidate;
import java.util.Map;
public interface ChatbotIndexServiceV1 {
  void index(ChatbotCatalogCandidate candidate);
  void publish(List<String> catalogIds);
  void write(String catalogId, String text, Map<String, Object> metadata);
  void delete(String catalogId);
  void syncKnowledgeBases();
}

