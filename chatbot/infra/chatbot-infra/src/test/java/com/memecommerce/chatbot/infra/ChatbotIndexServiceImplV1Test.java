package com.memecommerce.chatbot.infra;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.chatbot.contract.ChatbotCatalogCandidate;
import com.memecommerce.chatbot.domain.exception.ChatExceptionCode;
import com.memecommerce.chatbot.domain.exception.ChatbotCustomException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.bedrockagent.BedrockAgentClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

class ChatbotIndexServiceImplV1Test {

  @Test
  void allCatalogTypesUseTheCommerceCatalogDocumentPrefix() {
    var keys = new java.util.HashSet<String>();
    for (String type : List.of("PRODUCT", "EMOJI", "MEME_EMOJI", "EMOJI_ITEM")) {
      String key = ChatbotIndexServiceImplV1.documentKey(type + "#same-id");
      assertTrue(key.startsWith("commerce-catalog/"));
      assertTrue(keys.add(key));
      assertTrue(ChatbotIndexServiceImplV1.recommendationDocumentKey(type + "#same-id")
          .startsWith("commerce-catalog/"));
    }
  }

  @Test
  void writesSeparateTitleAndRecommendationDocumentsWithoutInventedAttributes() throws Exception {
    var s3 = mock(S3Client.class);
    var service = service(s3, mock(SqsClient.class));
    service.index(candidate());
    var body = ArgumentCaptor.forClass(RequestBody.class);
    verify(s3, times(4))
        .putObject(
            org.mockito.ArgumentMatchers.<Consumer<PutObjectRequest.Builder>>any(), body.capture());

    var mapper = new ObjectMapper();
    var titleMetadata =
        mapper
            .readTree(body.getAllValues().get(0).contentStreamProvider().newStream())
            .get("metadataAttributes");
    var recommendedMetadata =
        mapper
            .readTree(body.getAllValues().get(2).contentStreamProvider().newStream())
            .get("metadataAttributes");
    assertEquals("TITLE", titleMetadata.get("documentType").asText());
    assertEquals("RECOMMENDATION", recommendedMetadata.get("documentType").asText());
    assertEquals("COMING_SOON", recommendedMetadata.get("status").asText());
    assertEquals("CUTE", recommendedMetadata.get("tags").get(0).asText());
    assertEquals("상품명: 후드", text(body.getAllValues().get(1)));
    String recommendation = text(body.getAllValues().get(3));
    assertTrue(recommendation.contains("설명: 따뜻한 후드"));
    assertTrue(recommendation.contains("태그: 귀여운"));
    assertFalse(recommendation.contains("집들이"));
    assertFalse(recommendation.contains("<b>"));
  }

  @Test
  void deletesBothDocumentsAndTheirMetadataWhenCatalogBecomesPrivate() {
    var s3 = mock(S3Client.class);
    List<String> keys = new ArrayList<>();
    when(s3.deleteObject(org.mockito.ArgumentMatchers.<Consumer<DeleteObjectRequest.Builder>>any()))
        .thenAnswer(
            invocation -> {
              var builder = DeleteObjectRequest.builder();
              invocation.<Consumer<DeleteObjectRequest.Builder>>getArgument(0).accept(builder);
              keys.add(builder.build().key());
              return DeleteObjectResponse.builder().build();
            });
    service(s3, mock(SqsClient.class)).delete("PRODUCT#p");
    assertEquals(
        List.of(
            ChatbotIndexServiceImplV1.documentKey("PRODUCT#p"),
            ChatbotIndexServiceImplV1.documentKey("PRODUCT#p") + ".metadata.json",
            ChatbotIndexServiceImplV1.recommendationDocumentKey("PRODUCT#p"),
            ChatbotIndexServiceImplV1.recommendationDocumentKey("PRODUCT#p") + ".metadata.json"),
        keys);
  }

  @Test
  void invalidIdAndQueueFailureUseDistinctDomainCodes() {
    var queue = mock(SqsClient.class);
    var service = service(mock(S3Client.class), queue);
    assertEquals(
        ChatExceptionCode.INVALID_CATALOG_ID,
        assertThrows(ChatbotCustomException.class, () -> service.publish(List.of(" "))).getCode());
    when(queue.sendMessage(
            org.mockito.ArgumentMatchers.<Consumer<SendMessageRequest.Builder>>any()))
        .thenThrow(new IllegalStateException("private ARN"));
    var exception =
        assertThrows(ChatbotCustomException.class, () -> service.publish(List.of("PRODUCT#p")));
    assertEquals(ChatExceptionCode.INDEX_FAILED, exception.getCode());
    assertFalse(exception.getMessage().contains("private"));
  }

  private static ChatbotIndexServiceImplV1 service(S3Client s3, SqsClient sqs) {
    return new ChatbotIndexServiceImplV1(
        s3, sqs, mock(BedrockAgentClient.class), new ObjectMapper(), "bucket", "queue", Map.of());
  }

  private static ChatbotCatalogCandidate candidate() {
    return ChatbotCatalogCandidate.of(
        "PRODUCT#p",
        "p",
        "PRODUCT",
        "후드",
        "<b>따뜻한 후드</b>",
        "100",
        "",
        "FASHION",
        "COMING_SOON",
        List.of("CUTE"),
        List.of("RED"),
        List.of("S"));
  }

  private static String text(RequestBody body) throws Exception {
    try (var stream = body.contentStreamProvider().newStream()) {
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    }
  }
}
