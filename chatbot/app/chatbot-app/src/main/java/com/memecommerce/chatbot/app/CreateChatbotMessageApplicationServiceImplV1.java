package com.memecommerce.chatbot.app;

import com.memecommerce.chatbot.contract.CreateChatbotMessageApplicationServiceV1;
import com.memecommerce.chatbot.contract.CreateChatbotMessageRequest;
import com.memecommerce.chatbot.contract.CreateChatbotMessageResponse;
import com.memecommerce.chatbot.domain.entity.ChatbotMessage;
import com.memecommerce.chatbot.domain.entity.ChatbotMode;
import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import com.memecommerce.chatbot.domain.policy.ChatbotRecommendationPolicy;
import com.memecommerce.chatbot.domain.policy.ChatbotSupportIntentPolicy;
import com.memecommerce.chatbot.port.ChatbotKnowledgeServiceV1;
import java.util.List;
import java.util.Objects;

public final class CreateChatbotMessageApplicationServiceImplV1
    implements CreateChatbotMessageApplicationServiceV1 {
  private final ChatbotKnowledgeServiceV1 knowledgeService;

  public CreateChatbotMessageApplicationServiceImplV1(ChatbotKnowledgeServiceV1 knowledgeService) {
    this.knowledgeService = Objects.requireNonNull(knowledgeService);
  }

  @Override
  public CreateChatbotMessageResponse create(CreateChatbotMessageRequest request) {
    // 1) 고객센터는 상품 검색 없이 안내 자료만 사용한다.
    if (ChatbotRecommendationPolicy.isConversationalMessage(request.getMessage())) {
      return new CreateChatbotMessageResponse(
          ChatbotMessage.CONVERSATION_GUIDE.getMessage(),
          ChatbotMode.GUIDE.getCode(),
          List.of(),
          List.of());
    }
    // 2) 상품 요청은 고객센터 답변을 생성하지 않고 상품 추천 기능으로 안내한다.
    if (ChatbotSupportIntentPolicy.isProductRequest(request.getMessage())) {
      return new CreateChatbotMessageResponse(
          ChatbotMessage.PRODUCT_RECOMMENDATION_GUIDE.getMessage(),
          ChatbotMode.GUIDE.getCode(),
          List.of(),
          List.of());
    }
    try {
      return knowledgeService.guide(request);
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.OPERATION_FAILED, exception);
    }
  }
}
