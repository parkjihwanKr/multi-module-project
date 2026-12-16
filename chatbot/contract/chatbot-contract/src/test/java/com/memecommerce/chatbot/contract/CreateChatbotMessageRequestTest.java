package com.memecommerce.chatbot.contract;

import static org.junit.jupiter.api.Assertions.*;

import com.memecommerce.chatbot.domain.entity.ChatbotMode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import org.junit.jupiter.api.Test;

class CreateChatbotMessageRequestTest {
  @Test
  void shoppingEndpointIsNoLongerAccepted() {
    assertThrows(
        ChatbotCustomException.class,
        () ->
            CreateChatbotMessageRequest.of(
                "shopping", "후드", "CATALOG", "", "", "", null, null, null));
  }

  @Test
  void supportCannotSwitchToProductSearch() {
    var request =
        CreateChatbotMessageRequest.of("support", "구매 방법", "CATALOG", "", "", "", null, null, null);
    assertEquals(ChatbotMode.GUIDE, request.getMode());
  }

  @Test
  void invalidMessagesAreRejectedBeforeCallingAws() {
    assertThrows(
        ChatbotCustomException.class,
        () -> CreateChatbotMessageRequest.of(" ", "GUIDE", "", "", null, null, null));
    assertThrows(
        ChatbotCustomException.class,
        () -> CreateChatbotMessageRequest.of("a".repeat(1001), "GUIDE", "", "", null, null, null));
  }
}
