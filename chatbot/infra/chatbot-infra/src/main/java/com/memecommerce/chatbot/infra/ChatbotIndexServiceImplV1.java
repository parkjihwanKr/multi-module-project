package com.memecommerce.chatbot.infra;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.chatbot.contract.ChatbotCatalogCandidate;
import com.memecommerce.chatbot.domain.entity.*;
import com.memecommerce.chatbot.domain.exception.*;
import com.memecommerce.chatbot.port.ChatbotIndexServiceV1;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.bedrockagent.BedrockAgentClient;
import software.amazon.awssdk.services.bedrockagent.model.ConflictException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.sqs.SqsClient;

public final class ChatbotIndexServiceImplV1 implements ChatbotIndexServiceV1 {
  private final S3Client s3;
  private final SqsClient sqs;
  private final BedrockAgentClient agent;
  private final ObjectMapper mapper;
  private final String documentBucket;
  private final String queueUrl;
  private final Map<String, String> dataSources;

  public ChatbotIndexServiceImplV1(
      S3Client s3,
      SqsClient sqs,
      BedrockAgentClient agent,
      ObjectMapper mapper,
      String documentBucket,
      String queueUrl,
      Map<String, String> dataSources) {
    this.s3 = s3;
    this.sqs = sqs;
    this.agent = agent;
    this.mapper = mapper;
    this.documentBucket = documentBucket;
    this.queueUrl = queueUrl;
    this.dataSources = Map.copyOf(dataSources);
  }

  @Override
  public void index(ChatbotCatalogCandidate item) {
    try {
      // 1) 옵션과 판매 상태를 명시적 필터 메타데이터로 구성한다.
      Map<String, Object> metadata = new LinkedHashMap<>();
      metadata.put(ChatbotField.CATALOG_ID.getCode(), item.getCatalogId());
      metadata.put(ChatbotField.SOURCE_TYPE.getCode(), item.getSourceType());
      metadata.put(ChatbotField.CATEGORY.getCode(), item.getCategory());
      metadata.put(ChatbotField.STATUS.getCode(), item.getStatus());
      if (!item.getTags().isEmpty()) {
        metadata.put(ChatbotField.TAGS.getCode(), item.getTags());
      }
      if (!item.getColors().isEmpty()) {
        metadata.put(ChatbotField.COLORS.getCode(), item.getColors());
      }
      if (!item.getSizes().isEmpty()) {
        metadata.put(ChatbotField.SIZES.getCode(), item.getSizes());
      }
      // 2) 상품명과 추천용 문서를 구분해 같은 KB에 저장한다.
      metadata.put("documentType", "TITLE");
      write(item.getCatalogId(), ChatbotCatalogDocumentBuilder.title(item), metadata);

      metadata.put("documentType", "RECOMMENDATION");
      writeDocument(
          recommendationDocumentKey(item.getCatalogId()),
          ChatbotCatalogDocumentBuilder.recommendation(item),
          metadata);
    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INDEX_FAILED, exception);
    }
  }

  // 3) 같은 상품의 변경은 같은 FIFO 그룹으로 직렬 처리한다.
  @Override
  public void publish(List<String> catalogIds) {
    try {
      catalogIds.stream()
          .distinct()
          .forEach(
              id -> {
                validateId(id);
                sqs.sendMessage(
                    builder ->
                        builder
                            .queueUrl(queueUrl)
                            .messageBody(id)
                            .messageGroupId(documentKey(id).replace("/", "-"))
                            .messageDeduplicationId(UUID.randomUUID().toString()));
              });

    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INDEX_FAILED, exception);
    }
  }

  @Override
  public void write(String catalogId, String text, Map<String, Object> metadata) {
    writeDocument(documentKey(catalogId), text, metadata);
  }

  private void writeDocument(String key, String text, Map<String, Object> metadata) {
    try {
      byte[] json = metadataJson(metadata);
      // 메타데이터를 먼저 저장하고 본문을 마지막에 저장한다.
      s3.putObject(
          builder ->
              builder.bucket(documentBucket).key(key + ".metadata.json").contentType("application/json"),
          RequestBody.fromBytes(json));
      s3.putObject(
          builder -> builder.bucket(documentBucket).key(key).contentType("text/plain; charset=utf-8"),
          RequestBody.fromString(text, StandardCharsets.UTF_8));
    } catch (IOException | RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INDEX_FAILED, exception);
    }
  }

  private byte[] metadataJson(Map<String, Object> metadata) throws IOException {
    byte[] customMetadata = mapper.writeValueAsBytes(metadata);
    if (customMetadata.length > ChatbotValue.METADATA_BYTES_LIMIT.getValue()) {
      throw new ChatbotCustomException(ChatExceptionCode.INVALID_METADATA);
    }
    return mapper.writeValueAsBytes(Map.of(ChatbotField.METADATA_ATTRIBUTES.getCode(), metadata));
  }

  // 4) 본문과 메타데이터를 함께 삭제해 비공개 문서를 동기화 대상에서 제외한다.
  @Override
  public void delete(String catalogId) {
    try {
      String key = documentKey(catalogId);
      s3.deleteObject(builder -> builder.bucket(documentBucket).key(key));
      s3.deleteObject(builder -> builder.bucket(documentBucket).key(key + ".metadata.json"));
      String recommendationKey = recommendationDocumentKey(catalogId);
      s3.deleteObject(builder -> builder.bucket(documentBucket).key(recommendationKey));
      s3.deleteObject(builder -> builder.bucket(documentBucket).key(recommendationKey + ".metadata.json"));

    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INDEX_FAILED, exception);
    }
  }

  public static String documentKey(String catalogId) {
    validateId(catalogId);
    try {
      return "commerce-catalog/"
          + HexFormat.of()
              .formatHex(
                  MessageDigest.getInstance("SHA-256")
                      .digest(catalogId.getBytes(StandardCharsets.UTF_8)))
          + ".txt";
    } catch (NoSuchAlgorithmException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INDEX_FAILED, exception);
    }
  }

  public static String recommendationDocumentKey(String catalogId) {
    return documentKey(catalogId).replace(".txt", ".recommendation.txt");
  }

  private static void validateId(String id) {
    if (id == null || id.isBlank() || id.length() > ChatbotValue.CATALOG_ID_LIMIT.getValue()) {
      throw new ChatbotCustomException(ChatExceptionCode.INVALID_CATALOG_ID);
    }
  }

  // 5) 상품·안내 KB를 동기화하며 이미 진행 중인 작업은 다음 주기로 넘긴다.
  @Override
  public void syncKnowledgeBases() {
    try {
      dataSources.forEach(
          (knowledgeBase, dataSource) -> {
            try {
              agent.startIngestionJob(
                  builder -> builder.knowledgeBaseId(knowledgeBase).dataSourceId(dataSource));
            } catch (ConflictException exception) {
              // 이전 동기화가 진행 중이면 다음 주기에 반영한다.
            }
          });

    } catch (RuntimeException exception) {
      throw ChatbotCustomException.from(ChatExceptionCode.INDEX_FAILED, exception);
    }
  }
}
