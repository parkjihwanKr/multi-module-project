package com.memecommerce.chatbot.app;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.chatbot.contract.*;
import com.memecommerce.chatbot.port.ChatbotKnowledgeServiceV1;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CreateChatbotMessageApplicationServiceImplV1Test {
  private final ChatbotKnowledgeServiceV1 knowledge = mock(ChatbotKnowledgeServiceV1.class);
  private final CreateChatbotMessageApplicationServiceImplV1 app =
      new CreateChatbotMessageApplicationServiceImplV1(knowledge);

  @Test
  void greetingDoesNotQueryKnowledgeBaseOrReturnProducts() {
    var request =
        CreateChatbotMessageRequest.of("support", "안녕!", "GUIDE", "", "", "", null, null, null);
    var response = app.create(request);
    assertEquals("GUIDE", response.getKind());
    assertTrue(response.getProducts().isEmpty());
    verifyNoInteractions(knowledge);
  }

  @Test
  void supportAlwaysUsesGuideIncludingLegacyCatalogMode() {
    var request =
        CreateChatbotMessageRequest.of("support", "결제 방법", "CATALOG", "", "", "", null, null, null);
    var expected =
        new CreateChatbotMessageResponse("주문 화면에서 결제해 주세요.", "GUIDE", List.of(), List.of("이용 안내"));
    when(knowledge.guide(request)).thenReturn(expected);
    assertSame(expected, app.create(request));
    assertEquals("GUIDE", request.getMode().getCode());
    verify(knowledge).guide(request);
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "20대 남성 OOTD 룩을 하나 추천해줘", "20대 남성 OOTD 룩을 하나 추천해 줘",
      "귀여운 키링 추천해주세요", "여름 코디 좀 부탁해", "빨간 후드 찾아줘", "선물 골라줘"
  })
  void productRequestsGuideUserToRecommendationWithoutCallingKnowledgeBase(String message) {
    var response = app.create(request(message));
    assertEquals("GUIDE", response.getKind());
    assertTrue(response.getAnswer().contains("미야오봇2"));
    assertTrue(response.getAnswer().contains("상품 추천"));
    assertTrue(response.getAnswer().contains("드롭다운"));
    assertTrue(response.getProducts().isEmpty());
    assertTrue(response.getSources().isEmpty());
    verifyNoInteractions(knowledge);
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "로그인 하는 방법 알려줘", "추천 상품은 어디서 확인하나요?",
      "상품 추천 기능 사용 방법 알려줘", "로그인 방법을 추천해줘", "주문 취소 방법 알려줘"
  })
  void supportQuestionsStillUseGuideKnowledgeBase(String message) {
    var request = request(message);
    var expected = new CreateChatbotMessageResponse(
        "이용 안내입니다.", "GUIDE", List.of(), List.of("이용 안내"));
    when(knowledge.guide(request)).thenReturn(expected);
    assertSame(expected, app.create(request));
    verify(knowledge).guide(request);
  }

  private static CreateChatbotMessageRequest request(String message) {
    return CreateChatbotMessageRequest.of("support", message, "GUIDE", "", "", "", null, null, null);
  }
}
