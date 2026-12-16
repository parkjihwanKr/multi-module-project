package com.memecommerce.chatbot.port;

import com.memecommerce.chatbot.contract.CreateChatbotMessageRequest;
import com.memecommerce.chatbot.contract.CreateChatbotMessageResponse;

public interface ChatbotKnowledgeServiceV1 {
  CreateChatbotMessageResponse guide(CreateChatbotMessageRequest request);
}