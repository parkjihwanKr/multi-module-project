package com.memecommerce.chatbot.adapters.lambda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.memecommerce.chatbot.contract.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateChatbotMessageHandlerTest {
  private APIGatewayV2HTTPEvent event(String id, String body) {
    return APIGatewayV2HTTPEvent.builder()
        .withPathParameters(Map.of("id", id))
        .withBody(body)
        .build();
  }

  @Test
  void invalidInputDoesNotInvokeBedrockApplication() {
    var app = mock(CreateChatbotMessageApplicationServiceV1.class);
    var handler = new CreateChatbotMessageHandler(app);
    assertEquals(
        400, handler.handleRequest(event("support", "{\"message\":\" \"}"), null).getStatusCode());
    assertEquals(400, handler.handleRequest(event("support", "null"), null).getStatusCode());
    assertEquals(400, handler.handleRequest(event("support", "{"), null).getStatusCode());
    assertEquals(
        400, handler.handleRequest(event("unknown", "{\"message\":\"검색\"}"), null).getStatusCode());
    verifyNoInteractions(app);
  }

  @Test
  void supportCannotSwitchToProductSearchAndResponseIsWrapped() {
    var app = mock(CreateChatbotMessageApplicationServiceV1.class);
    when(app.create(any()))
        .thenReturn(new CreateChatbotMessageResponse("안내", "GUIDE", List.of(), List.of()));
    var response =
        new CreateChatbotMessageHandler(app)
            .handleRequest(event("support", "{\"message\":\"검색\",\"mode\":\"CATALOG\"}"), null);
    assertEquals(200, response.getStatusCode());
    assertTrue(response.getBody().contains("\"answer\":\"안내\""));
    var request = ArgumentCaptor.forClass(CreateChatbotMessageRequest.class);
    verify(app).create(request.capture());
    assertEquals("GUIDE", request.getValue().getMode().getCode());
  }

  @Test
  void internalExceptionsAreNotExposed() {
    var app = mock(CreateChatbotMessageApplicationServiceV1.class);
    when(app.create(any())).thenThrow(new IllegalStateException("private model ARN"));
    var response =
        new CreateChatbotMessageHandler(app)
            .handleRequest(event("support", "{\"message\":\"검색\"}"), null);
    assertEquals(500, response.getStatusCode());
    assertFalse(response.getBody().contains("private model"));
  }

  @Test
  void validationErrorCodesAndSaleFilterReachTheContract() {
    var app = mock(CreateChatbotMessageApplicationServiceV1.class);
    var handler = new CreateChatbotMessageHandler(app);
    var invalid =
        handler.handleRequest(
            event("support", "{\"message\":\"후드\",\"status\":\"SOLD_OUT\"}"), null);
    assertEquals(400, invalid.getStatusCode());
    assertTrue(invalid.getBody().contains("CHATBOT-INVALID-STATUS"));
    verifyNoInteractions(app);
    when(app.create(any()))
        .thenReturn(new CreateChatbotMessageResponse("안내", "GUIDE", List.of(), List.of()));
    assertEquals(
        200,
        handler
            .handleRequest(
                event(
                    "support",
                    "{\"message\":\"후드\",\"mode\":\"CATALOG\",\"status\":\"COMING_SOON\"}"),
                null)
            .getStatusCode());
    verify(app).create(argThat(request -> request.getStatus().equals("COMING_SOON")));
  }
}
