package com.memecommerce.chatbot.adapters.lambda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.chatbot.contract.ChatbotIndexApplicationServiceV1;
import java.util.*;
import org.junit.jupiter.api.Test;

class ConsumeChatbotCatalogIndexHandlerTest {
  @Test
  void returnsFailedMessageIdForSqsRetry() {
    var app = mock(ChatbotIndexApplicationServiceV1.class);
    doThrow(new IllegalStateException("S3 failed")).when(app).index("PRODUCT#p");
    var message = new SQSEvent.SQSMessage();
    message.setMessageId("retry");
    message.setBody("PRODUCT#p");
    var event = new SQSEvent();
    event.setRecords(List.of(message));
    var response = new ConsumeChatbotCatalogIndexHandler(app).handleRequest(event, null);
    assertEquals("retry", response.getBatchItemFailures().get(0).getItemIdentifier());
  }
}
