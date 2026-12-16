package com.memecommerce.chatbot.wiring;

import com.memecommerce.chatbot.app.*;
import com.memecommerce.chatbot.contract.*;
import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import com.memecommerce.chatbot.infra.*;
import com.memecommerce.commerce.catalog.infra.export.repository.ChatbotCatalogQueryDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.export.service.ChatbotCatalogQueryOutboundPortImplV1;
import com.memecommerce.platform.aws.bedrock.BedrockClients;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.vector.VectorClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.Map;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

public final class ChatbotWiring {
  private ChatbotWiring() {}

  public static CreateChatbotMessageApplicationServiceV1 application() {
    return MessageHolder.INSTANCE;
  }

  public static ChatbotIndexApplicationServiceV1 indexApplication() {
    return IndexHolder.INSTANCE;
  }

  private static final class MessageHolder {
    private static final CreateChatbotMessageApplicationServiceV1 INSTANCE = createApplication();
  }

  private static final class IndexHolder {
    private static final ChatbotIndexApplicationServiceV1 INSTANCE = createIndexApplication();
  }

  private static Region region() {
    return Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));
  }

  private static ChatbotCatalogQueryOutboundPortImplV1 catalog() {
    return new ChatbotCatalogQueryOutboundPortImplV1(
        new ChatbotCatalogQueryDdbAdapterV1(
            AwsDdbClients.ddbClient(), required("COMMERCE_CATALOG_TABLE")));
  }

  private static CreateChatbotMessageApplicationServiceV1 createApplication() {
    return new CreateChatbotMessageApplicationServiceImplV1(
        new ChatbotKnowledgeServiceImplV1(
            BedrockClients.knowledgeRuntime(region()), required("GUIDE_KNOWLEDGE_BASE_ID"),
            required("BEDROCK_MODEL_ID"), required("BEDROCK_MODEL_ARN")));
  }

  private static ChatbotIndexApplicationServiceV1 createIndexApplication() {
    return new ChatbotIndexApplicationServiceImplV1(
        new ChatbotIndexServiceImplV1(
            VectorClients.documents(region()),
            SqsClient.builder()
                .region(region())
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .build(),
            BedrockClients.agent(region()),
            JsonMapperFactory.defaultMapper(),
            required("CHATBOT_DOCUMENT_BUCKET"),
            required("CHATBOT_INDEX_QUEUE_URL"),
            Map.of(
                required("COMMERCE_CATALOG_KNOWLEDGE_BASE_ID"),
                required("COMMERCE_CATALOG_DATA_SOURCE_ID"),
                required("GUIDE_KNOWLEDGE_BASE_ID"),
                required("GUIDE_DATA_SOURCE_ID"))),
        catalog());
  }

  private static String required(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank())
      throw new ChatbotCustomException(ChatExceptionCode.CONFIGURATION_FAILED);
    return value;
  }
}
