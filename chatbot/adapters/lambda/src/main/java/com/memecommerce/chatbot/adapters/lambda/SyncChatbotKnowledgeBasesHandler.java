package com.memecommerce.chatbot.adapters.lambda;

import com.amazonaws.services.lambda.runtime.*;
import com.memecommerce.chatbot.wiring.ChatbotWiring;
import java.util.Map;

public final class SyncChatbotKnowledgeBasesHandler
    implements RequestHandler<Map<String, Object>, String> {

  @Override
  public String handleRequest(Map<String, Object> event, Context context) {
    ChatbotWiring.indexApplication().syncKnowledgeBases();
    return "동기화를 요청했습니다.";
  }
}
