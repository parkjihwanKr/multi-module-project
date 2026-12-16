package com.memecommerce.chatbot.infra;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.chatbot.contract.CreateChatbotMessageRequest;
import java.util.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockagentruntime.BedrockAgentRuntimeClient;
import software.amazon.awssdk.services.bedrockagentruntime.model.*;

class ChatbotKnowledgeServiceImplV1Test {
  @Test
  void guideFailurePreservesAwsCauseWithoutExposingItToTheClient() {
    var client = mock(BedrockAgentRuntimeClient.class);
    var cause = AccessDeniedException.builder().message("GetInferenceProfile denied").build();
    when(client.retrieveAndGenerate(
            org.mockito.ArgumentMatchers.<Consumer<RetrieveAndGenerateRequest.Builder>>any()))
        .thenThrow(cause);
    var service = new ChatbotKnowledgeServiceImplV1(client, "guide", "model", "arn");
    var error = assertThrows(
        com.memecommerce.chatbot.domain.exception.ChatbotCustomException.class,
        () -> service.guide(CreateChatbotMessageRequest.of("로그인 방법", "GUIDE", "", "", null, null, null)));
    assertSame(cause, error.getCause());
    assertFalse(error.getMessage().contains("GetInferenceProfile"));
  }

  @Test
  void claudeGuideUsesInferenceProfileAndReturnsCitedAnswer() {
    var client = mock(BedrockAgentRuntimeClient.class);
    String profileArn =
        "arn:aws:bedrock:ap-northeast-2:123456789012:inference-profile/global.anthropic.claude-sonnet-5";
    when(client.retrieveAndGenerate(
            org.mockito.ArgumentMatchers.<Consumer<RetrieveAndGenerateRequest.Builder>>any()))
        .thenAnswer(
            invocation -> {
              var builder = RetrieveAndGenerateRequest.builder();
              invocation
                  .<Consumer<RetrieveAndGenerateRequest.Builder>>getArgument(0)
                  .accept(builder);
              var config =
                  builder.build().retrieveAndGenerateConfiguration().knowledgeBaseConfiguration();
              assertEquals("guide", config.knowledgeBaseId());
              assertEquals(profileArn, config.modelArn());
              var orchestration = config.orchestrationConfiguration();
              assertNotNull(orchestration);
              String orchestrationPrompt = orchestration.promptTemplate().textPromptTemplate();
              assertTrue(orchestrationPrompt.contains("$query$"));
              assertTrue(orchestrationPrompt.contains("$conversation_history$"));
              assertTrue(orchestrationPrompt.contains("$output_format_instructions$"));
              assertEquals(
                  "disabled",
                  orchestration.additionalModelRequestFields().get("thinking").asMap().get("type").asString());
              var generation = config.generationConfiguration();
              assertNull(generation.inferenceConfig().textInferenceConfig().temperature());
              assertEquals(
                  "disabled",
                  generation
                      .additionalModelRequestFields()
                      .get("thinking")
                      .asMap()
                      .get("type")
                      .asString());
              assertTrue(
                  generation.promptTemplate().textPromptTemplate().contains("$search_results$"));
              assertFalse(generation.promptTemplate().textPromptTemplate().contains("%[1]%"));
              return RetrieveAndGenerateResponse.builder()
                  .output(RetrieveAndGenerateOutput.builder().text("배송 안내입니다.").build())
                  .citations(
                      Citation.builder()
                          .retrievedReferences(
                              RetrievedReference.builder()
                                  .metadata(Map.of("title", Document.fromString("배송 정책")))
                                  .build())
                          .build())
                  .build();
            });
    var service =
        new ChatbotKnowledgeServiceImplV1(
            client, "guide", "global.anthropic.claude-sonnet-5", profileArn);
    var response =
        service.guide(CreateChatbotMessageRequest.of("배송", "GUIDE", "", "", null, null, null));
    assertEquals("배송 안내입니다.", response.getAnswer());
    assertEquals(List.of("배송 정책"), response.getSources());
  }

  @Test
  void sonnet55DoesNotSendUnsupportedDisabledThinking() {
    var client = mock(BedrockAgentRuntimeClient.class);
    String profileArn =
        "arn:aws:bedrock:ap-northeast-2:123456789012:inference-profile/global.anthropic.claude-sonnet-5-5";
    when(client.retrieveAndGenerate(
            org.mockito.ArgumentMatchers.<Consumer<RetrieveAndGenerateRequest.Builder>>any()))
        .thenAnswer(invocation -> {
          var builder = RetrieveAndGenerateRequest.builder();
          invocation.<Consumer<RetrieveAndGenerateRequest.Builder>>getArgument(0).accept(builder);
          var config = builder.build().retrieveAndGenerateConfiguration().knowledgeBaseConfiguration();
          assertEquals(profileArn, config.modelArn());
          assertFalse(config.generationConfiguration().additionalModelRequestFields().containsKey("thinking"));
          assertFalse(config.orchestrationConfiguration().additionalModelRequestFields().containsKey("thinking"));
          return RetrieveAndGenerateResponse.builder().build();
        });
    var service = new ChatbotKnowledgeServiceImplV1(
        client, "guide", "global.anthropic.claude-sonnet-5-5", profileArn);
    service.guide(CreateChatbotMessageRequest.of("로그인 방법", "GUIDE", "", "", null, null, null));
    verify(client).retrieveAndGenerate(
        org.mockito.ArgumentMatchers.<Consumer<RetrieveAndGenerateRequest.Builder>>any());
  }

  @ParameterizedTest
  @CsvSource(value = {
      "로그인은 어떻게 하나요?|/login에서 Kakao 버튼으로 로그인하세요.|로그인 안내",
      "주문 내역은 어디서 보나요?|마이페이지의 주문 내역을 확인하세요.|주문 안내",
      "환불 방법을 알려주세요.|주문 상세의 환불 안내를 확인하세요.|환불 안내"
  }, delimiter = '|')
  void novaGuideRequestsCitationsAndReturnsDocumentAnswerWithItsSource(
      String message, String answer, String title) {
    var client = mock(BedrockAgentRuntimeClient.class);
    when(client.retrieveAndGenerate(
            org.mockito.ArgumentMatchers.<Consumer<RetrieveAndGenerateRequest.Builder>>any()))
        .thenAnswer(invocation -> {
          var builder = RetrieveAndGenerateRequest.builder();
          invocation.<Consumer<RetrieveAndGenerateRequest.Builder>>getArgument(0).accept(builder);
          var request = builder.build();
          assertEquals(message, request.input().text());
          var config = request.retrieveAndGenerateConfiguration().knowledgeBaseConfiguration();
          String prompt = config.generationConfiguration().promptTemplate().textPromptTemplate();
          assertTrue(prompt.contains("처음 사용하는 사람"));
          assertTrue(prompt.contains("각 항목을 반드시 새 줄"));
          assertTrue(prompt.contains("문장까지 완결"));
          assertTrue(prompt.contains("자료에 이유가 없다면"));
          assertEquals(1600, config.generationConfiguration().inferenceConfig().textInferenceConfig().maxTokens());
          assertEquals(500, config.orchestrationConfiguration().inferenceConfig().textInferenceConfig().maxTokens());
          assertTrue(prompt.contains("%[1]%"));
          assertTrue(prompt.contains("$output_format_instructions$"));
          assertTrue(prompt.indexOf("$query$") < prompt.indexOf("$search_results$"));
          assertTrue(config.generationConfiguration().additionalModelRequestFields().isEmpty());
          return RetrieveAndGenerateResponse.builder()
              .output(RetrieveAndGenerateOutput.builder().text(answer).build())
              .citations(Citation.builder().retrievedReferences(RetrievedReference.builder()
                  .metadata(Map.of("title", Document.fromString(title)))
                  .build()).build())
              .build();
        });
    var service = new ChatbotKnowledgeServiceImplV1(
        client, "guide", "apac.amazon.nova-lite-v1:0", "arn:aws:bedrock:ap-northeast-2:123456789012:inference-profile/apac.amazon.nova-lite-v1:0");
    var response = service.guide(
        CreateChatbotMessageRequest.of(message, "GUIDE", "", "", null, null, null));
    assertEquals(answer, response.getAnswer());
    assertEquals(List.of(title), response.getSources());
    assertTrue(response.getProducts().isEmpty());
  }

  @Test
  void guideWithoutEvidenceDoesNotReturnUngroundedModelAnswer() {
    var client = mock(BedrockAgentRuntimeClient.class);
    when(client.retrieveAndGenerate(
            org.mockito.ArgumentMatchers.<Consumer<RetrieveAndGenerateRequest.Builder>>any()))
        .thenReturn(
            RetrieveAndGenerateResponse.builder()
                .output(RetrieveAndGenerateOutput.builder().text("추측한 안내").build())
                .build());
    var service = new ChatbotKnowledgeServiceImplV1(client, "guide", "model", "arn");
    var response =
        service.guide(CreateChatbotMessageRequest.of("방법", "GUIDE", "", "", null, null, null));
    assertTrue(response.getAnswer().contains("찾지 못했습니다"));
  }
}
