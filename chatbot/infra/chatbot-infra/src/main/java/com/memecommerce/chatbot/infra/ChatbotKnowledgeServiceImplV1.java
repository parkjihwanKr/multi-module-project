package com.memecommerce.chatbot.infra;

import com.memecommerce.chatbot.contract.CreateChatbotMessageRequest;
import com.memecommerce.chatbot.contract.CreateChatbotMessageResponse;
import com.memecommerce.chatbot.domain.entity.ChatbotField;
import com.memecommerce.chatbot.domain.entity.ChatbotMessage;
import com.memecommerce.chatbot.domain.entity.ChatbotMode;
import com.memecommerce.chatbot.domain.entity.ChatbotValue;
import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import com.memecommerce.chatbot.port.ChatbotKnowledgeServiceV1;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockagentruntime.BedrockAgentRuntimeClient;
import software.amazon.awssdk.services.bedrockagentruntime.model.*;

public final class ChatbotKnowledgeServiceImplV1 implements ChatbotKnowledgeServiceV1 {

  private static final System.Logger LOGGER =
      System.getLogger(ChatbotKnowledgeServiceImplV1.class.getName());

  private final BedrockAgentRuntimeClient knowledgeRuntime;
  private final String guideKnowledgeBase;
  private final String modelId;
  private final String modelArn;

  public ChatbotKnowledgeServiceImplV1(
      BedrockAgentRuntimeClient knowledgeRuntime,
      String guideKnowledgeBase,
      String modelId,
      String modelArn) {
    this.knowledgeRuntime = knowledgeRuntime;
    this.guideKnowledgeBase = guideKnowledgeBase;
    this.modelId = modelId;
    this.modelArn = modelArn;
  }

  @Override
  public CreateChatbotMessageResponse guide(CreateChatbotMessageRequest request) {
    try {
      // 1) 안내 문서 검색과 답변 생성 설정을 분리한다.
      RetrieveAndGenerateResponse response =
          knowledgeRuntime.retrieveAndGenerate(
              builder -> configureRequest(builder, request.getMessage()));

      // 2) 인용 근거가 있는 답변만 공개한다.
      if (response.citations().stream()
          .noneMatch(citation -> !citation.retrievedReferences().isEmpty())) {
        LOGGER.log(
            System.Logger.Level.WARNING,
            "고객센터 답변 인용 없음: kb=" + guideKnowledgeBase + ", model=" + modelId);
      }
      return new CreateChatbotMessageResponse(
          groundedAnswer(response), ChatbotMode.GUIDE.getCode(), List.of(), sourceTitles(response));
    } catch (RuntimeException exception) {
      LOGGER.log(
          System.Logger.Level.ERROR,
          "고객센터 KB 답변 생성 실패: kb=" + guideKnowledgeBase + ", model=" + modelId,
          exception);
      throw ChatbotCustomException.from(ChatExceptionCode.GUIDE_FAILED, exception);
    }
  }

  private void configureRequest(RetrieveAndGenerateRequest.Builder builder, String message) {
    Duration timeout = Duration.ofSeconds(ChatbotValue.GUIDE_SECONDS.getValue());
    var knowledgeConfiguration =
        KnowledgeBaseRetrieveAndGenerateConfiguration.builder()
            .knowledgeBaseId(guideKnowledgeBase)
            .modelArn(modelArn)
            .retrievalConfiguration(retrievalConfiguration())
            .orchestrationConfiguration(orchestrationConfiguration())
            .generationConfiguration(generationConfiguration())
            .build();

    builder
        .overrideConfiguration(
            options -> options.apiCallTimeout(timeout).apiCallAttemptTimeout(timeout))
        .input(RetrieveAndGenerateInput.builder().text(message).build())
        .retrieveAndGenerateConfiguration(
            RetrieveAndGenerateConfiguration.builder()
                .type(RetrieveAndGenerateType.KNOWLEDGE_BASE)
                .knowledgeBaseConfiguration(knowledgeConfiguration)
                .build());
  }

  private static KnowledgeBaseRetrievalConfiguration retrievalConfiguration() {
    var searchConfiguration =
        KnowledgeBaseVectorSearchConfiguration.builder()
            .numberOfResults(ChatbotValue.GUIDE_RESULT_LIMIT.getValue())
            .overrideSearchType(SearchType.SEMANTIC)
            .build();
    return KnowledgeBaseRetrievalConfiguration.builder()
        .vectorSearchConfiguration(searchConfiguration)
        .build();
  }

  private OrchestrationConfiguration orchestrationConfiguration() {
    return OrchestrationConfiguration.builder()
        .promptTemplate(
            PromptTemplate.builder()
                .textPromptTemplate(ChatbotMessage.GUIDE_ORCHESTRATION_PROMPT.getMessage())
                .build())
        .additionalModelRequestFields(generationFields())
        .inferenceConfig(
            InferenceConfig.builder()
                .textInferenceConfig(
                    TextInferenceConfig.builder()
                        .maxTokens(ChatbotValue.GUIDE_QUERY_TOKENS.getValue())
                        .build())
                .build())
        .build();
  }

  private GenerationConfiguration generationConfiguration() {
    String prompt = ChatbotMessage.GUIDE_PROMPT.getMessage()
        + ChatbotMessage.GUIDE_READABILITY_INSTRUCTION.getMessage();
    if (modelId.contains("amazon.nova") || modelArn.contains("amazon.nova")) {
      prompt += ChatbotMessage.NOVA_GUIDE_CITATION_INSTRUCTION.getMessage();
    }
    var textConfiguration =
        TextInferenceConfig.builder().maxTokens(ChatbotValue.GUIDE_TOKENS.getValue()).build();
    return GenerationConfiguration.builder()
        .additionalModelRequestFields(generationFields())
        .promptTemplate(
            PromptTemplate.builder()
                .textPromptTemplate(prompt)
                .build())
        .inferenceConfig(InferenceConfig.builder().textInferenceConfig(textConfiguration).build())
        .build();
  }

  private Map<String, Document> generationFields() {
    // Sonnet 5의 기본 추론을 꺼 고객센터 안내의 응답 예산을 지킨다.
    if (modelId.endsWith("anthropic.claude-sonnet-5")
        || modelArn.endsWith("anthropic.claude-sonnet-5")) {
      return Map.of("thinking", Document.fromMap(Map.of("type", Document.fromString("disabled"))));
    }
    return Map.of();
  }

  private static String groundedAnswer(RetrieveAndGenerateResponse response) {
    boolean hasEvidence =
        response.citations().stream()
            .anyMatch(citation -> !citation.retrievedReferences().isEmpty());
    if (!hasEvidence
        || response.output() == null
        || response.output().text() == null
        || response.output().text().isBlank()) {
      return ChatbotMessage.GUIDE_EMPTY.getMessage();
    }
    return response.output().text();
  }

  private static List<String> sourceTitles(RetrieveAndGenerateResponse response) {
    return response.citations().stream()
        .flatMap(citation -> citation.retrievedReferences().stream())
        .map(reference -> reference.metadata().get(ChatbotField.TITLE.getCode()))
        .filter(Objects::nonNull)
        .filter(Document::isString)
        .map(Document::asString)
        .distinct()
        .toList();
  }
}
