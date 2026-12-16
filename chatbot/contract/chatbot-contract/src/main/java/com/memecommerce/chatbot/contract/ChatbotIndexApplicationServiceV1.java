package com.memecommerce.chatbot.contract;

import java.util.List;

public interface ChatbotIndexApplicationServiceV1 {
  void publish(List<String> catalogIds);

  void index(String catalogId);

  void syncKnowledgeBases();
}
